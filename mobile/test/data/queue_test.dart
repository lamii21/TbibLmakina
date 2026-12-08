import 'dart:io';

import 'package:drift/drift.dart' show driftRuntimeOptions;
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/clock_skew.dart';
import 'package:tbiblmakina/data/local/connection.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/queue/operation_replayer.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/remote/api_error.dart';

import '../support/fakes.dart';

void main() {
  late AppDatabase db;
  late PendingOperationQueue queue;
  late TestClient client;

  setUp(() async {
    db = memoryDatabase();
    queue = PendingOperationQueue(db);
    client = TestClient();
    await client.signIn();
  });

  tearDown(() => db.close());

  Future<void> add(String type, String group, [Map<String, dynamic> payload = const {}]) => queue.enqueue(
    type: type,
    entityType: 'Test',
    entityId: group,
    groupId: group,
    payload: {'label': '$type@$group', ...payload},
  );

  ReplayContext context() => ReplayContext(client.client, db, client.skew);

  test('replays in input order and removes only accepted operations', () async {
    final sent = <String>[];
    Future<void> handler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async =>
        sent.add(p['label'] as String);
    await add('A', 'work-order:1');
    await add('B', 'part:9');
    await add('A', 'work-order:1', {'label': 'A2'});

    final report = await OperationReplayer(queue, {'A': handler, 'B': handler}).replay(context());

    expect(sent, ['A@work-order:1', 'B@part:9', 'A2']);
    expect(report.sent, 3);
    expect(await queue.count(), 0);
  });

  test('a network error stops the replay and keeps the operation for later', () async {
    var calls = 0;
    Future<void> handler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
      calls++;
      throw ApiError(code: ApiError.network);
    }

    await add('A', 'g1');
    await add('A', 'g2');
    final report = await OperationReplayer(queue, {'A': handler}).replay(context());

    expect(report.stoppedOffline, isTrue);
    expect(calls, 1, reason: 'nothing else is attempted while offline');
    final ops = await queue.ordered();
    expect(ops, hasLength(2));
    expect(ops.first.attempts, 1);
    expect(ops.first.state, OperationState.pending);
  });

  test('an expired session stops the replay without touching the queue', () async {
    Future<void> handler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async =>
        throw ApiError(code: ApiError.sessionExpired);
    await add('A', 'g1');
    await add('A', 'g2');

    final report = await OperationReplayer(queue, {'A': handler}).replay(context());

    expect(report.sessionExpired, isTrue);
    final ops = await queue.ordered();
    expect(ops, hasLength(2));
    expect(ops.every((o) => o.state == OperationState.pending && o.attempts == 0), isTrue);
  });

  test('a refusal blocks only its own group: a refused part issue never blocks the work order (correction B)',
      () async {
    final sent = <String>[];
    Future<void> handler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
      if (op.type == 'STOCK_ISSUE') {
        throw ApiError(code: 'INSUFFICIENT_STOCK', status: 409, message: 'not enough');
      }
      sent.add(p['label'] as String);
    }

    await add('STOCK_ISSUE', 'part:ROU', {'label': 'issue'});
    await add('STOCK_RETURN', 'part:ROU', {'label': 'return-after-issue'});
    await add('WORK_ORDER_REPORT', 'work-order:1', {'label': 'report'});
    await add('WORK_ORDER_TRANSITION', 'work-order:1', {'label': 'done'});

    final handlers = {for (final t in ['STOCK_ISSUE', 'STOCK_RETURN', 'WORK_ORDER_REPORT', 'WORK_ORDER_TRANSITION']) t: handler};
    final report = await OperationReplayer(queue, handlers).replay(context());

    expect(sent, ['report', 'done']);
    expect(report.failed, 1);
    final left = await queue.ordered();
    expect(left.map((o) => o.type), ['STOCK_ISSUE', 'STOCK_RETURN']);
    expect(left.first.state, OperationState.failed);
    expect(left.first.lastErrorCode, 'INSUFFICIENT_STOCK');
    expect(left.last.state, OperationState.pending, reason: 'blocked behind the refused issue, not failed');

    // Un rejeu suivant ne renvoie pas l'opération refusée tant que le technicien n'a pas choisi « Réessayer ».
    final again = await OperationReplayer(queue, handlers).replay(context());
    expect(again.sent, 0);
    await queue.retry(left.first.seq);
    expect((await queue.ordered()).first.state, OperationState.pending);
  });

  test('an unknown operation type is set aside as FAILED', () async {
    await add('FROM_THE_FUTURE', 'g1');
    final report = await OperationReplayer(queue, {}).replay(context());
    expect(report.failed, 1);
    expect((await queue.ordered()).single.lastErrorCode, 'UNKNOWN_OPERATION');
  });

  test('versions returned during a replay are chained to the next PUT of the same object', () async {
    final ctx = context();
    expect(ctx.versionFor('work-order:1', 3), 3);
    ctx.serverVersion('work-order:1', 4);
    expect(ctx.versionFor('work-order:1', 3), 4);
    expect(ctx.versionFor('work-order:2', 7), 7);
  });

  test('phone timestamps are corrected by the clock offset at send time', () async {
    final ctx = ReplayContext(client.client, db, ClockSkew(initial: const Duration(minutes: -3)));
    expect(ctx.phoneTime('2026-12-08T10:00:00.000Z'), '2026-12-08T09:57:00.000Z');
    expect(ctx.phoneTime(null), isNull);
  });

  group('encrypted database (ENF-22)', () {
    late Directory dir;

    setUp(() => dir = Directory.systemTemp.createTempSync('tbl-db-'));

    tearDown(() {
      try {
        dir.deleteSync(recursive: true);
      } on FileSystemException {
        // Windows garde parfois le fichier verrouillé quelques instants.
      }
    });

    const key = '00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff';

    test('pending operations survive an app restart', () async {
      driftRuntimeOptions.dontWarnAboutMultipleDatabases = true;
      final file = File('${dir.path}/tbl.db');
      final first = AppDatabase(encryptedExecutor(file, key));
      await PendingOperationQueue(first).enqueue(
        type: 'METER_READING_CREATE',
        entityType: 'MeterReading',
        entityId: 'r1',
        groupId: 'meter:m1',
        payload: {'id': 'r1'},
      );
      await first.close();

      final reopened = AppDatabase(encryptedExecutor(file, key));
      final ops = await PendingOperationQueue(reopened).ordered();
      expect(ops.single.entityId, 'r1');
      await reopened.close();

      // Le fichier n'est pas lisible en clair.
      final header = file.readAsBytesSync().take(16).toList();
      expect(String.fromCharCodes(header), isNot(startsWith('SQLite format 3')));
    });

    test('the database does not open with another key', () async {
      driftRuntimeOptions.dontWarnAboutMultipleDatabases = true;
      final file = File('${dir.path}/tbl.db');
      final first = AppDatabase(encryptedExecutor(file, key));
      await first.writeState('k', 'v');
      await first.close();

      final wrong = AppDatabase(encryptedExecutor(file, 'ff' * 32));
      await expectLater(wrong.readState('k'), throwsA(anything));
      await wrong.close();
    });
  });
}
