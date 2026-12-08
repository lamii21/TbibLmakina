import 'package:drift/drift.dart' show Value;
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/clock_skew.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/local/secret_store.dart';
import 'package:tbiblmakina/data/queue/handlers.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/remote/api_error.dart';
import 'package:tbiblmakina/data/repositories/equipment_repository.dart';
import 'package:tbiblmakina/data/sync/sync_service.dart';

import '../support/fakes.dart';

void main() {
  late AppDatabase db;
  late PendingOperationQueue queue;
  late TestClient client;

  setUp(() async {
    db = memoryDatabase();
    queue = PendingOperationQueue(db);
    client = TestClient();
  });

  tearDown(() => db.close());

  group('SessionTokens (ADR 0008)', () {
    test('two parallel calls share one refresh: the rotated token is never presented twice', () async {
      await client.secrets.write(SecretKeys.refreshToken, 'refresh-1');
      client.fake.route((r) {
        if (r.path != '/auth/refresh') return null;
        return FakeResponse.ok(tokenResponse('access-2', 'refresh-2'));
      });
      client.fake.on('GET', '/work-orders', (_) => FakeResponse.ok({'content': []}));

      final calls = [client.client.get<Map<String, dynamic>>('/work-orders'), client.client.get<Map<String, dynamic>>('/work-orders')];
      await Future.wait(calls);

      expect(client.fake.calls('POST', '/auth/refresh'), hasLength(1));
      expect(client.fake.calls('POST', '/auth/refresh').single.json['refreshToken'], 'refresh-1');
      expect(await client.secrets.read(SecretKeys.refreshToken), 'refresh-2');
      expect(client.fake.calls('GET', '/work-orders').every((r) => r.headers['Authorization'] == 'Bearer access-2'),
          isTrue);
    });

    test('a refused refresh ends the session but keeps the local database and the queue', () async {
      await client.secrets.write(SecretKeys.refreshToken, 'stolen-or-expired');
      client.fake.on('POST', '/auth/refresh', (_) => FakeResponse.problem(401, 'REFRESH_TOKEN_REUSED'));
      await queue.enqueue(type: 'X', entityType: 'T', entityId: '1', groupId: 'g', payload: {});
      await db.writeState(SyncKeys.ownerUserId, 'u-imane');

      await expectLater(
        client.client.get<Object?>('/work-orders'),
        throwsA(isA<ApiError>().having((e) => e.code, 'code', ApiError.sessionExpired)),
      );
      expect(client.expiredCalls, 1);
      expect(await client.secrets.read(SecretKeys.refreshToken), isNull);
      expect(await queue.count(), 1);
      expect(await db.readState(SyncKeys.ownerUserId), 'u-imane');
    });

    test('a refresh without network is not a session expiry', () async {
      await client.secrets.write(SecretKeys.refreshToken, 'refresh-1');
      client.fake.offline = true;
      await expectLater(
        client.client.get<Object?>('/work-orders'),
        throwsA(isA<ApiError>().having((e) => e.isNetwork, 'network', isTrue)),
      );
      expect(client.expiredCalls, 0);
      expect(await client.secrets.read(SecretKeys.refreshToken), 'refresh-1');
    });
  });

  group('meter reading through the queue (EF-06)', () {
    late EquipmentRepository equipment;
    final phoneNow = DateTime.utc(2026, 12, 8, 10, 0);

    setUp(() async {
      equipment = EquipmentRepository(db, queue, now: () => phoneNow);
      await db.into(db.meters).insert(MetersCompanion.insert(
        id: 'm1',
        equipmentId: 'e1',
        name: 'Heures de marche',
        kind: 'COUNTER',
        unit: 'h',
        currentValue: const Value(1200),
      ));
    });

    test('a counter never goes backwards, checked before anything is queued', () async {
      final meter = await (db.select(db.meters)..where((t) => t.id.equals('m1'))).getSingle();
      await expectLater(equipment.recordReading(meter, 1199), throwsA(isA<ReadingDecreasing>()));
      expect(await queue.count(), 0);
      expect(readingAccepted(kind: 'GAUGE', value: 10, previous: 80), isTrue);
    });

    test('local write and queued operation are atomic; a lost response is resent with the same id', () async {
      final meter = await (db.select(db.meters)..where((t) => t.id.equals('m1'))).getSingle();
      final reading = await equipment.recordReading(meter, 1250);

      final updated = await (db.select(db.meters)..where((t) => t.id.equals('m1'))).getSingle();
      expect(updated.currentValue, 1250);
      final op = (await queue.ordered()).single;
      expect(op.type, OperationType.meterReadingCreate);
      expect(op.groupId, OperationGroup.meter('m1'));

      // Le téléphone retarde de 2 minutes sur le serveur.
      final skew = ClockSkew(initial: const Duration(minutes: 2));
      final test = TestClient(skew: skew);
      await test.signIn();
      final service = SyncService(db: db, queue: queue, api: test.client, skew: skew, handlers: operationHandlers());

      // 1er envoi : le serveur enregistre puis la réponse se perd (réseau coupé).
      var serverCommitted = 0;
      test.fake.route((r) {
        if (r.path != '/meters/m1/readings') return null;
        serverCommitted++;
        return serverCommitted == 1 ? FakeResponse.lost : const FakeResponse(200, {'id': 'x'});
      });
      final first = await service.push();
      expect(first.stoppedOffline, isTrue);
      expect(await queue.count(), 1, reason: 'kept until a 2xx is received');

      final second = await service.push();
      expect(second.sent, 1);
      expect(await queue.count(), 0);

      final posts = test.fake.calls('POST', '/meters/m1/readings');
      expect(posts.map((r) => r.json['id']).toSet(), {reading.id}, reason: 'idempotent: same id on every attempt');
      expect(posts.last.json['readAt'], '2026-12-08T10:02:00.000Z');
      expect(posts.last.json['value'], 1250);
      final stored = await (db.select(db.meterReadings)..where((t) => t.id.equals(reading.id))).getSingle();
      expect(stored.pending, isFalse);
      expect(await db.readState(SyncKeys.clockOffsetMs), '120000');
    });
  });

  group('SyncService', () {
    test('an expired session during sync keeps every pending operation and reports it', () async {
      await client.secrets.write(SecretKeys.refreshToken, 'refresh-old');
      client.fake.on('POST', '/auth/refresh', (_) => FakeResponse.problem(401, 'REFRESH_TOKEN_EXPIRED'));
      await queue.enqueue(
        type: OperationType.meterReadingCreate,
        entityType: 'MeterReading',
        entityId: 'r1',
        groupId: 'meter:m1',
        payload: {'id': 'r1', 'meterId': 'm1', 'value': 5, 'readAt': '2026-12-08T10:00:00.000Z'},
      );
      final service = SyncService(db: db, queue: queue, api: client.client, skew: client.skew, handlers: operationHandlers());

      final outcome = await service.sync();

      expect(outcome.sessionExpired, isTrue);
      expect(await queue.count(), 1);
      expect((await queue.ordered()).single.attempts, 0);
      expect(await db.readState(SyncKeys.lastSyncError), ApiError.sessionExpired);
    });

    test('offline: nothing is lost, the status turns orange', () async {
      await client.signIn();
      client.fake.offline = true;
      await queue.enqueue(type: OperationType.meterReadingCreate, entityType: 'MeterReading', entityId: 'r1',
          groupId: 'meter:m1', payload: {'id': 'r1', 'meterId': 'm1', 'value': 5, 'readAt': '2026-12-08T10:00:00.000Z'});
      final service = SyncService(db: db, queue: queue, api: client.client, skew: client.skew, handlers: operationHandlers());

      final outcome = await service.sync();

      expect(outcome.offline, isTrue);
      final status = SyncStatus.from(await queue.ordered(), lastError: await db.readState(SyncKeys.lastSyncError));
      expect(status.health, SyncHealth.pending);
      expect(status.pending, 1);
    });

    test('status colours: green when everything is sent, red on a refused operation', () {
      expect(const SyncStatus().health, SyncHealth.upToDate);
      expect(const SyncStatus(pending: 2).health, SyncHealth.pending);
      expect(const SyncStatus(pending: 2, failed: 1).health, SyncHealth.error);
      expect(const SyncStatus(lastError: 'SESSION_EXPIRED').health, SyncHealth.error);
      expect(const SyncStatus(lastError: 'NETWORK').health, SyncHealth.upToDate);
    });

    test('only one sync runs at a time', () async {
      await client.signIn();
      client.fake.offline = true;
      final service = SyncService(db: db, queue: queue, api: client.client, skew: client.skew, handlers: operationHandlers());
      final a = service.sync();
      final b = service.sync();
      expect(identical(a, b), isTrue);
      await a;
    });
  });
}
