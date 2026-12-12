import 'dart:io';

import 'package:dio/dio.dart';
import 'package:drift/drift.dart' show Value;
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/clock_skew.dart';
import 'package:tbiblmakina/core/work_order_state_machine.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/queue/handlers.dart';
import 'package:tbiblmakina/data/queue/operation_replayer.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/repositories/execution_repository.dart';
import 'package:tbiblmakina/data/sync/downloader.dart';

import '../support/fakes.dart';

void main() {
  late AppDatabase db;
  late PendingOperationQueue queue;
  late TestClient client;
  late Directory files;
  late Directory camera;
  late ExecutionRepository repo;
  late LocalUser imane;
  // Le téléphone retarde de 2 minutes : heure serveur = heure du téléphone + 2 min.
  final skew = ClockSkew(initial: const Duration(minutes: 2));
  var phoneNow = DateTime.utc(2026, 12, 8, 12);

  setUp(() async {
    db = memoryDatabase();
    queue = PendingOperationQueue(db);
    client = TestClient(skew: skew);
    await client.signIn();
    files = Directory.systemTemp.createTempSync('tbl-files-');
    camera = Directory.systemTemp.createTempSync('tbl-camera-');
    phoneNow = DateTime.utc(2026, 12, 8, 12);
    repo = ExecutionRepository(db, queue, AttachmentFiles(() async => files), skew, now: () => phoneNow);
    imane = localUserFromMe(meJson());
    await db.into(db.localUsers).insert(imane);
  });

  tearDown(() async {
    await db.close();
    for (final d in [files, camera]) {
      try {
        d.deleteSync(recursive: true);
      } on FileSystemException {
        // Windows garde parfois un fichier verrouillé quelques instants.
      }
    }
  });

  String photo([String name = 'cam.jpg']) {
    final file = File('${camera.path}/$name')..writeAsBytesSync([0xFF, 0xD8, 0xFF, 0xE0, 0, 0, 0xFF, 0xD9]);
    return file.path;
  }

  Future<void> addWorkOrder({String status = 'IN_PROGRESS', String type = 'CORRECTIVE', bool loto = false,
      DateTime? downtimeStart, List<String> allowed = const ['WAITING_PARTS', 'DONE']}) async {
    await db.into(db.workOrders).insert(WorkOrdersCompanion.insert(
      id: 'wo1',
      number: 'OT-2026-000003',
      title: 'Roulements de broche',
      type: type,
      priority: 'HIGH',
      status: status,
      equipmentId: 'e-trn',
      equipmentCode: 'CAS-TRN-03',
      equipmentName: 'Tour bi-broche',
      lotoRequired: Value(loto),
      downtimeStart: Value(downtimeStart),
      allowedTransitionsJson: Value('["${allowed.join('","')}"]'),
      serverVersion: const Value(5),
    ));
  }

  Future<ReplayReport> replay() =>
      OperationReplayer(queue, operationHandlers()).replay(ReplayContext(client.client, db, skew));

  Map<String, dynamic> detail(int version, [Map<String, dynamic> extra = const {}]) => {
    'summary': {'id': 'wo1', 'version': version},
    ...extra,
  };

  group('offline execution of a corrective work order, then replay', () {
    test('DONE lists what is missing, then the whole intervention is sent in order with corrected times',
        () async {
      await addWorkOrder(downtimeStart: DateTime.utc(2026, 12, 8, 7));
      await db.into(db.parts).insert(PartsCompanion.insert(id: 'p-rou', reference: 'ROU-7014', name: 'Roulement', unit: 'u'));

      await expectLater(repo.transition('wo1', 'DONE'), throwsA(isA<TransitionBlocked>().having((e) => e.missing,
          'missing', [TransitionPrecondition.reportIncomplete, TransitionPrecondition.laborRequired,
            TransitionPrecondition.restartTimeRequired])));

      await repo.saveReport('wo1', causeCodeId: 'c-wear', remedyCodeId: 'r-replace', actionReport: ' Roulements remplacés ');
      final timer = await repo.startTimer('wo1', imane);
      phoneNow = DateTime.utc(2026, 12, 8, 12, 30);
      await expectLater(repo.transition('wo1', 'DONE'), throwsA(isA<TransitionBlocked>()));
      await repo.stopTimer(timer.id);
      await repo.issuePart('wo1', 'p-rou', 2);
      await repo.addWorkOrderPhoto('wo1', AttachmentKind.photoAfter, photo());
      await repo.setMachineRestartedAt('wo1', DateTime.utc(2026, 12, 8, 12, 25));
      await repo.transition('wo1', 'DONE');

      final wo = await (db.select(db.workOrders)).getSingle();
      expect(wo.status, 'DONE');
      expect(wo.downtimeEnd, DateTime.utc(2026, 12, 8, 12, 27), reason: 'shown in server time');
      expect([for (final op in await queue.ordered()) op.type], [
        OperationType.workOrderReport,
        OperationType.laborAdd,
        OperationType.stockIssue,
        OperationType.attachmentUpload,
        OperationType.workOrderTransition,
      ]);
      expect((await queue.ordered())[2].groupId, OperationGroup.part('p-rou'));

      client.fake.on('PUT', '/work-orders/wo1/report', (_) => FakeResponse.ok(detail(6)));
      client.fake.on('POST', '/work-orders/wo1/labor', (_) => FakeResponse.ok(detail(6)));
      client.fake.on('POST', '/work-orders/wo1/parts/issues',
          (_) => FakeResponse.problem(409, 'INSUFFICIENT_STOCK', extra: {'quantityAvailable': 1}));
      client.fake.on('POST', '/work-orders/wo1/attachments', (_) => const FakeResponse(201, {'id': 'x'}));
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.ok(detail(7)));

      final report = await replay();

      expect(report.sent, 4);
      expect(report.failed, 1);
      final put = client.fake.calls('PUT', '/work-orders/wo1/report').single.json;
      expect(put['version'], 5);
      expect(put['actionReport'], 'Roulements remplacés');
      final labor = client.fake.calls('POST', '/work-orders/wo1/labor').single.json;
      expect(labor['id'], timer.id);
      expect(labor['startedAt'], '2026-12-08T12:02:00.000Z');
      expect(labor['finishedAt'], '2026-12-08T12:32:00.000Z');
      final upload = client.fake.calls('POST', '/work-orders/wo1/attachments').single;
      expect(upload.data, isA<FormData>());
      expect(upload.query['kind'], 'PHOTO_AFTER');
      final transition = client.fake.calls('POST', '/work-orders/wo1/transitions').single.json;
      expect(transition['to'], 'DONE');
      // Phase 7 (ADR 0015) : la version de base est celle lue AVANT la saisie, gelée dans la file, même si le
      // rapport a fait avancer la version entre-temps ; le serveur s'en sert pour détecter un retour en arrière.
      expect(transition['baseVersion'], 5, reason: 'base frozen at enqueue, not the version returned by the report');
      expect(transition['version'], 5);
      expect(transition['operationId'], isNotEmpty);
      expect(transition['occurredAt'], isNotNull);
      expect(put['base'], {'symptomCodeId': null, 'causeCodeId': null, 'remedyCodeId': null, 'actionReport': null},
          reason: 'report values read before the offline input');
      expect(transition['machineRestartedAt'], '2026-12-08T12:27:00.000Z');

      final left = await queue.ordered();
      expect(left.single.type, OperationType.stockIssue, reason: 'correction B: only the part issue is FAILED');
      expect(left.single.lastErrorCode, 'INSUFFICIENT_STOCK');
      expect((await db.select(db.workOrders).getSingle()).serverVersion, 7);
      final attachment = await db.select(db.attachments).getSingle();
      expect(attachment.uploaded, isTrue);
      expect(files.listSync(), isEmpty, reason: 'local file deleted after the 2xx');
    });

    test('a replay cut between the report and DONE resumes with the version acknowledged before the cut',
        () async {
      await addWorkOrder(type: 'PREVENTIVE');
      await repo.saveReport('wo1', actionReport: 'Contrôle fait');
      await repo.addLabor('wo1', imane, DateTime.utc(2026, 12, 8, 10), DateTime.utc(2026, 12, 8, 11));
      await repo.transition('wo1', 'DONE');
      client.fake.on('PUT', '/work-orders/wo1/report', (_) => FakeResponse.ok(detail(6)));
      client.fake.on('POST', '/work-orders/wo1/labor', (_) => FakeResponse.lost);

      final first = await replay();
      expect(first.stoppedOffline, isTrue);

      client.fake.on('POST', '/work-orders/wo1/labor', (_) => FakeResponse.ok(detail(6)));
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.ok(detail(7)));
      final second = await replay();

      expect(second.failed, 0);
      expect(client.fake.calls('POST', '/work-orders/wo1/transitions').single.json['baseVersion'], 5,
          reason: 'the frozen base survives the cut and the acknowledged report version (ADR 0015)');
      expect((await db.select(db.workOrders).getSingle()).serverVersion, 7);
      expect(await queue.count(), 0);
    });
  });

  group('lost responses are recognised on replay (ADR 0014 §2)', () {
    test('a transition already applied on the server counts as sent', () async {
      await addWorkOrder(allowed: ['WAITING_PARTS']);
      await repo.transition('wo1', 'WAITING_PARTS');
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.problem(409, 'INVALID_TRANSITION',
          extra: {'from': 'WAITING_PARTS', 'to': 'WAITING_PARTS'}));
      client.fake.on('GET', '/work-orders/wo1', (_) => FakeResponse.ok(detail(8)));

      final report = await replay();

      expect(report.sent, 1);
      expect((await db.select(db.workOrders).getSingle()).serverVersion, 8);
    });

    test('a report the server already has is a success; another content is a real conflict', () async {
      await addWorkOrder();
      await repo.saveReport('wo1', causeCodeId: 'c1', remedyCodeId: 'r1', actionReport: 'Fait');
      client.fake.on('PUT', '/work-orders/wo1/report', (_) => FakeResponse.problem(409, 'CONCURRENT_MODIFICATION'));
      client.fake.on('GET', '/work-orders/wo1', (_) => FakeResponse.ok(detail(6, {
        'causeCode': {'id': 'c1'},
        'remedyCode': {'id': 'r1'},
        'actionReport': 'Fait',
      })));
      expect((await replay()).sent, 1);

      await repo.saveReport('wo1', causeCodeId: 'c1', remedyCodeId: 'r1', actionReport: 'Fait, essais OK');
      client.fake.on('GET', '/work-orders/wo1', (_) => FakeResponse.ok(detail(9, {'actionReport': 'Écrit au bureau'})));
      final conflict = await replay();
      expect(conflict.failed, 1);
      expect((await queue.ordered()).single.lastErrorCode, 'CONCURRENT_MODIFICATION');

      // « Réessayer » : le technicien choisit d'écraser, la version actuelle du serveur est relue.
      await queue.retry((await queue.ordered()).single.seq);
      client.fake.on('PUT', '/work-orders/wo1/report', (_) => FakeResponse.ok(detail(10)));
      expect((await replay()).sent, 1);
      expect(client.fake.calls('PUT', '/work-orders/wo1/report').last.json['version'], 9);
    });

    test('a pending photo whose file has gone is set aside, the other groups go on', () async {
      await addWorkOrder();
      final attachment = await repo.addWorkOrderPhoto('wo1', AttachmentKind.photoBefore, photo());
      File(attachment.localPath!).deleteSync();

      final report = await replay();

      expect(report.failed, 1);
      expect((await queue.ordered()).single.lastErrorCode, localFileMissing);
    });
  });

  group('lockout of a criticality A machine (EI-07)', () {
    Future<void> addSteps() async {
      for (final (i, id) in ['s1', 's2'].indexed) {
        await db.into(db.lockoutSteps).insert(LockoutStepsCompanion.insert(
            id: id, workOrderId: 'wo1', position: i, labelFr: 'Étape $i'));
      }
    }

    test('start is refused until every step is checked with a proof photo and the lockout validated', () async {
      await addWorkOrder(status: 'PLANNED', type: 'PREVENTIVE', loto: true, allowed: ['IN_PROGRESS']);
      await addSteps();
      await expectLater(repo.transition('wo1', 'IN_PROGRESS'), throwsA(isA<TransitionBlocked>()
          .having((e) => e.missing, 'missing', [TransitionPrecondition.lockoutRequired])));

      await repo.setLockoutStep('wo1', 's1', true);
      await expectLater(repo.completeLockout('wo1'), throwsA(isA<LockoutIncomplete>()
          .having((e) => e.uncheckedSteps, 'unchecked', 1).having((e) => e.proofPhoto, 'proof', isFalse)));
      await repo.setLockoutStep('wo1', 's2', true);
      await repo.addWorkOrderPhoto('wo1', AttachmentKind.lotoProof, photo());
      await repo.completeLockout('wo1');
      await repo.transition('wo1', 'IN_PROGRESS');
      await expectLater(repo.setLockoutStep('wo1', 's1', false), throwsA(isA<ActionNotAllowed>()));

      client.fake.on('PUT', '/work-orders/wo1/lockout/steps/*', (_) => FakeResponse.ok({}));
      client.fake.on('POST', '/work-orders/wo1/attachments', (_) => const FakeResponse(201, {}));
      client.fake.on('POST', '/work-orders/wo1/lockout/complete', (_) => FakeResponse.ok({'completed': true}));
      client.fake.on('GET', '/work-orders/wo1', (_) => FakeResponse.ok(detail(6)));
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.ok(detail(7)));

      expect((await replay()).sent, 5);
      expect(client.fake.calls('POST', '/work-orders/wo1/attachments').single.query['kind'], 'LOTO_PROOF');
      expect(client.fake.calls('POST', '/work-orders/wo1/transitions').single.json['baseVersion'], 5,
          reason: 'base read before the offline start, even though completing the lockout changed the version');
    });
  });

  group('routine (EF-23)', () {
    Future<void> addTasks() async {
      await db.into(db.workOrderTasks).insert(WorkOrderTasksCompanion.insert(
          id: 't1', workOrderId: 'wo1', position: 0, type: 'CHECK', label: 'Tester les arrêts d\'urgence',
          serverVersion: const Value(1)));
      await db.into(db.workOrderTasks).insert(WorkOrderTasksCompanion.insert(
          id: 't2', workOrderId: 'wo1', position: 1, type: 'MEASURE', label: 'Temps d\'arrêt', unit: const Value('ms'),
          minValue: const Value(0), maxValue: const Value(200), serverVersion: const Value(1)));
      await db.into(db.workOrderTasks).insert(WorkOrderTasksCompanion.insert(
          id: 't3', workOrderId: 'wo1', position: 2, type: 'PHOTO', label: 'Étiquette', serverVersion: const Value(1)));
    }

    test('steps are filled offline; DONE waits for all of them; task versions are chained', () async {
      await addWorkOrder(type: 'PREVENTIVE');
      await addTasks();
      await repo.saveReport('wo1', actionReport: 'RAS');
      await repo.addLabor('wo1', imane, DateTime.utc(2026, 12, 8, 10), DateTime.utc(2026, 12, 8, 11));

      await repo.checkTask('t1', true);
      await repo.measureTask('t2', 240);
      await expectLater(repo.transition('wo1', 'DONE'), throwsA(isA<TransitionBlocked>()
          .having((e) => e.missing, 'missing', [TransitionPrecondition.tasksIncomplete])));
      await repo.addTaskPhoto('t3', photo());
      await repo.measureTask('t2', 180, comment: 'Après réglage');
      await repo.transition('wo1', 'DONE');

      final t2 = await (db.select(db.workOrderTasks)..where((t) => t.id.equals('t2'))).getSingle();
      expect(t2.outOfRange, isFalse);
      expect((await db.select(db.workOrders).getSingle()).tasksDone, 3);

      var taskVersion = 1;
      client.fake.on('PUT', '/work-orders/wo1/tasks/*', (_) => FakeResponse.ok({'version': ++taskVersion}));
      client.fake.on('POST', '/work-orders/wo1/tasks/t3/photo', (_) => FakeResponse.ok({'version': 2}));
      client.fake.on('PUT', '/work-orders/wo1/report', (_) => FakeResponse.ok(detail(6)));
      client.fake.on('POST', '/work-orders/wo1/labor', (_) => FakeResponse.ok(detail(6)));
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.ok(detail(7)));

      expect((await replay()).failed, 0);
      final puts = client.fake.calls('PUT', '/work-orders/wo1/tasks/*');
      expect(puts[0].json, {
        'checked': true,
        'measuredValue': null,
        'comment': null,
        'version': 1,
        'base': {'checked': false, 'measuredValue': null, 'comment': null},
        'operationId': isNotEmpty,
      });
      expect(puts[1].json['measuredValue'], 240);
      expect(puts[2].json, {
        'checked': null,
        'measuredValue': 180,
        'comment': 'Après réglage',
        'version': 3,
        'base': {'checked': null, 'measuredValue': 240, 'comment': null},
        'operationId': isNotEmpty,
      }, reason: 'second input on t2: its base is the value of the first one (sent before it)');
    });

    test('the routine is filled only while the work is in progress', () async {
      await addWorkOrder(status: 'PLANNED');
      await addTasks();
      await expectLater(repo.checkTask('t1', true), throwsA(isA<ActionNotAllowed>()));
    });
  });

  test('a return cannot exceed the net quantity issued on the work order', () async {
    await addWorkOrder();
    await repo.issuePart('wo1', 'p1', 2);
    await repo.returnPart('wo1', 'p1', 1);
    await expectLater(repo.returnPart('wo1', 'p1', 2),
        throwsA(isA<ReturnExceedsIssued>().having((e) => e.issued, 'issued', 1)));
    expect((await db.select(db.workOrderPartLines).getSingle()).quantityIssued, 1);
  });

  test('quick work request: created offline with its photo, sent with the client id and source MOBILE', () async {
    await db.into(db.equipmentItems).insert(EquipmentItemsCompanion.insert(
        id: 'e-prs', code: 'CAS-PRS-02', name: 'Presse', status: 'RUNNING'));
    final request = await repo.createWorkRequest(
        equipmentId: 'e-prs', description: 'Fuite sous le vérin', urgency: 'HIGH', equipmentStopped: true,
        photos: [photo()]);
    expect((await db.select(db.equipmentItems).getSingle()).status, 'DOWN');
    final ops = await queue.ordered();
    expect(ops.map((o) => o.groupId).toSet(), {OperationGroup.workRequest(request.id)});

    client.fake.on('POST', '/work-requests', (_) => const FakeResponse(201, {'number': 'DI-2026-000042'}));
    client.fake.on('POST', '/work-requests/*/photos', (_) => const FakeResponse(201, {}));
    expect((await replay()).sent, 2);

    final sent = client.fake.calls('POST', '/work-requests').single.json;
    expect(sent['id'], request.id);
    expect(sent['source'], 'MOBILE');
    expect(sent['observedAt'], '2026-12-08T12:02:00.000Z');
    expect(client.fake.calls('POST', '/work-requests/*/photos').single.query['id'], isNotNull);
    expect((await db.select(db.workRequests).getSingle()).number, 'DI-2026-000042');
  });
}
