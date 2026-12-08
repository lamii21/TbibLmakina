import 'dart:convert';

import 'package:drift/drift.dart' show Value;
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/repositories/equipment_repository.dart';
import 'package:tbiblmakina/data/sync/downloader.dart';

import '../support/fakes.dart';

Map<String, dynamic> summary(String id, String number, {String status = 'IN_PROGRESS', String equipmentId = 'e-trn'}) => {
  'id': id,
  'number': number,
  'title': 'Roulements de broche tour bi-broche',
  'type': 'CORRECTIVE',
  'priority': 'HIGH',
  'status': status,
  'equipment': {'id': equipmentId, 'code': 'CAS-TRN-03', 'name': 'Tour bi-broche', 'criticality': 'B', 'status': 'DOWN', 'areaName': 'Usinage'},
  'plannedStart': '2026-12-08T08:00:00Z',
  'assignees': [{'id': 'u-imane', 'name': 'Imane Berrada', 'lead': true}],
  'lotoRequired': false,
  'lotoCompleted': false,
  'version': 4,
  'allowedTransitions': ['WAITING_PARTS', 'DONE'],
};

void main() {
  late AppDatabase db;
  late PendingOperationQueue queue;
  late TestClient client;
  late Downloader downloader;

  setUp(() async {
    db = memoryDatabase();
    queue = PendingOperationQueue(db);
    client = TestClient();
    await client.signIn();
    downloader = Downloader(client.client, db, queue);
    final api = client.fake;
    api.on('GET', '/auth/me', (_) => FakeResponse.ok(meJson()));
    api.on('GET', '/meta/work-order-transitions', (_) => FakeResponse.problem(404, 'RESOURCE_NOT_FOUND'));
    api.on('GET', '/failure-codes', (_) => FakeResponse.ok([
      {'id': 'fc1', 'type': 'SYMPTOM', 'code': 'VIB', 'labelFr': 'Vibrations', 'labelAr': 'اهتزازات'},
    ]));
    api.on('GET', '/equipment', (r) => FakeResponse.ok({
      'content': [
        {'id': 'e-trn', 'code': 'CAS-TRN-03', 'name': 'Tour bi-broche', 'status': 'DOWN', 'criticality': 'B', 'qrToken': 'QrTokenTRN03xyz', 'version': 2},
        {'id': 'e-prs', 'code': 'CAS-PRS-02', 'name': 'Presse', 'status': 'RUNNING', 'qrToken': 'QrTokenPRS02xyz', 'version': 1},
      ],
      'totalPages': 1,
    }));
    api.on('GET', '/work-orders', (_) => FakeResponse.ok({'content': [summary('wo1', 'OT-2026-000101')], 'totalPages': 1}));
    api.on('GET', '/work-orders/wo1', (_) => FakeResponse.ok({
      'summary': summary('wo1', 'OT-2026-000101'),
      'description': 'Bruit anormal',
      'lockout': {'required': false, 'completed': false, 'steps': []},
      'labor': [{'id': 'l1', 'technician': {'id': 'u-imane', 'name': 'Imane Berrada'}, 'startedAt': '2026-12-08T08:00:00Z', 'finishedAt': '2026-12-08T09:00:00Z'}],
      'attachments': [],
      'tasks': {'total': 0, 'done': 0},
    }));
    api.on('GET', '/work-orders/wo1/parts', (_) => FakeResponse.ok({
      'lines': [{'partId': 'p-rou', 'reference': 'ROU-7014', 'name': 'Roulement 7014', 'unit': 'pc', 'quantityReserved': 0, 'quantityIssued': 2, 'quantityAvailable': 6}],
    }));
    api.on('GET', '/equipment/e-trn/meters', (_) => FakeResponse.ok([
      {'id': 'm1', 'equipmentId': 'e-trn', 'name': 'Heures de marche', 'kind': 'COUNTER', 'unit': 'h', 'currentValue': 1200, 'version': 3},
    ]));
    api.on('GET', '/equipment/e-trn/documents', (_) => FakeResponse.ok([
      {'id': 'd1', 'equipmentId': 'e-trn', 'docType': 'MANUAL', 'title': 'Notice', 'fileName': 'notice.pdf', 'contentType': 'application/pdf', 'sizeBytes': 1024},
    ]));
    api.on('GET', '/equipment/e-trn/history', (_) => FakeResponse.ok({
      'events': [{'type': 'WORK_ORDER', 'id': 'wo0', 'occurredAt': '2026-11-02T10:00:00Z', 'reference': 'OT-2026-000050', 'title': 'Graissage', 'status': 'CLOSED'}],
    }));
    api.on('GET', '/equipment/e-trn/parts', (_) => FakeResponse.ok([
      {'id': 'p-rou', 'reference': 'ROU-7014', 'name': 'Roulement 7014', 'unit': 'pc', 'quantityAvailable': 6, 'belowMinimum': false},
    ]));
  });

  tearDown(() => db.close());

  test('downloads the technician scope, QR tokens included, and tolerates an older API without the meta endpoint',
      () async {
    await downloader.pull();

    final wo = await (db.select(db.workOrders)..where((t) => t.id.equals('wo1'))).getSingle();
    expect(wo.number, 'OT-2026-000101');
    expect(wo.serverVersion, 4);
    expect(jsonDecode(wo.allowedTransitionsJson), ['WAITING_PARTS', 'DONE']);
    expect((await db.select(db.laborEntries).get()).single.technicianName, 'Imane Berrada');
    expect((await db.select(db.workOrderPartLines).get()).single.quantityIssued, 2);
    expect((await db.select(db.meters).get()).single.currentValue, 1200);
    expect((await db.select(db.equipmentDocuments).get()).single.title, 'Notice');
    expect((await db.select(db.equipmentHistoryEntries).get()).single.reference, 'OT-2026-000050');
    expect((await db.select(db.failureCodes).get()).single.code, 'VIB');
    expect(await db.readState(SyncKeys.transitionsContract), isNull);

    // Scan hors ligne : le QR d'une machine sans OT est aussi résolu localement.
    client.fake.offline = true;
    final repo = EquipmentRepository(db, queue, api: client.client);
    expect((await repo.resolveQr('http://10.0.0.5:3000/q/QrTokenPRS02xyz')).code, 'CAS-PRS-02');
    expect((await repo.resolveQr('cas-trn-03')).id, 'e-trn');
    await expectLater(repo.resolveQr('http://x/q/UnknownToken123'),
        throwsA(isA<EquipmentNotFound>().having((e) => e.offline, 'offline', isTrue)));
  });

  test('a work order with pending local changes is not overwritten; a vanished one is removed only without pending changes',
      () async {
    await downloader.pull();
    await (db.update(db.workOrders)..where((t) => t.id.equals('wo1')))
        .write(const WorkOrdersCompanion(actionReport: Value('rapport local non envoyé')));
    await queue.enqueue(type: 'WORK_ORDER_REPORT', entityType: 'WorkOrder', entityId: 'wo1',
        groupId: OperationGroup.workOrder('wo1'), payload: {});
    await db.into(db.workOrders).insert(WorkOrdersCompanion.insert(
      id: 'wo-old', number: 'OT-2026-000001', title: 'Ancien', type: 'CORRECTIVE', priority: 'LOW',
      status: 'PLANNED', equipmentId: 'e-prs', equipmentCode: 'CAS-PRS-02', equipmentName: 'Presse'));

    await downloader.pull();

    final wo = await (db.select(db.workOrders)..where((t) => t.id.equals('wo1'))).getSingle();
    expect(wo.actionReport, 'rapport local non envoyé');
    expect(client.fake.calls('GET', '/work-orders/wo1'), hasLength(1), reason: 'detail skipped on the second pull');
    expect(await (db.select(db.workOrders)..where((t) => t.id.equals('wo-old'))).getSingleOrNull(), isNull);
  });

  test('a meter with a reading not yet sent keeps its local value', () async {
    await downloader.pull();
    await (db.update(db.meters)..where((t) => t.id.equals('m1'))).write(const MetersCompanion(currentValue: Value(1300)));
    await queue.enqueue(type: 'METER_READING_CREATE', entityType: 'MeterReading', entityId: 'r1',
        groupId: OperationGroup.meter('m1'), payload: {});

    await downloader.pull();

    expect((await db.select(db.meters).get()).single.currentValue, 1300);
  });

  test('the transitions contract is cached when the API offers it', () async {
    client.fake.on('GET', '/meta/work-order-transitions', (_) => FakeResponse.ok({'contractVersion': 1, 'transitions': []}));
    await downloader.pull();
    expect(jsonDecode((await db.readState(SyncKeys.transitionsContract))!)['contractVersion'], 1);
  });
}
