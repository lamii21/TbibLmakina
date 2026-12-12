import 'package:drift/drift.dart' show Value;
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/queue/handlers.dart';
import 'package:tbiblmakina/data/queue/operation_replayer.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';

import '../support/fakes.dart';

/// Envoi de la file en phase 7 (ADR 0015) : groupe d'envoi (ordre) distinct du groupe de blocage (isolation
/// des refus), parallélisme entre OT, version et valeurs de base gelées à la saisie.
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

  Future<void> addWorkOrder(String id, {int serverVersion = 5, DateTime? removedAt}) =>
      db.into(db.workOrders).insert(WorkOrdersCompanion.insert(
        id: id, number: 'OT-$id', title: 'OT $id', type: 'CORRECTIVE', priority: 'HIGH', status: 'IN_PROGRESS',
        equipmentId: 'e1', equipmentCode: 'CAS-TRN-03', equipmentName: 'Tour',
        serverVersion: Value(serverVersion), removedAt: Value(removedAt)));

  Future<void> labor(String workOrderId, int k) => queue.enqueue(
    type: OperationType.laborAdd,
    entityType: 'Labor',
    entityId: '$workOrderId-l$k',
    groupId: OperationGroup.workOrder(workOrderId),
    payload: {
      'workOrderId': workOrderId,
      'id': '$workOrderId-l$k',
      'startedAt': '2026-12-08T08:00:00.000Z',
      'finishedAt': '2026-12-08T08:30:00.000Z',
      'occurredAt': '2026-12-08T08:30:00.000Z',
    },
  );

  /// Sortie de pièce telle que l'écrit [ExecutionRepository] : bloquée avec sa pièce, envoyée avec son OT.
  Future<void> issue(String workOrderId, String partId) => queue.enqueue(
    type: OperationType.stockIssue,
    entityType: 'StockMovement',
    entityId: 'mv-$workOrderId',
    groupId: OperationGroup.part(partId),
    sendGroup: OperationGroup.workOrder(workOrderId),
    payload: {'id': 'mv-$workOrderId', 'workOrderId': workOrderId, 'partId': partId, 'quantity': 1,
        'occurredAt': '2026-12-08T08:40:00.000Z'},
  );

  Future<void> done(String workOrderId, int baseVersion) => queue.enqueue(
    type: OperationType.workOrderTransition,
    entityType: 'WorkOrder',
    entityId: workOrderId,
    groupId: OperationGroup.workOrder(workOrderId),
    baseVersion: baseVersion,
    payload: {'workOrderId': workOrderId, 'to': 'DONE', 'occurredAt': '2026-12-08T08:45:00.000Z'},
  );

  Future<ReplayReport> replay() =>
      OperationReplayer(queue, operationHandlers()).replay(ReplayContext(client.client, db, client.skew));

  int indexOf(String method, String path) =>
      client.fake.requests.indexWhere((r) => r.method == method && r.path == path);

  group('send group ≠ blocking group', () {
    test('part issue then DONE on the same work order, parallel replay on: the issue arrives first and is accepted',
        () async {
      for (final id in ['wo1', 'wo2', 'wo3']) {
        await addWorkOrder(id);
      }
      await labor('wo2', 1);
      await issue('wo1', 'p1');
      await labor('wo3', 1);
      await done('wo1', 5);
      client.fake.latency = const Duration(milliseconds: 20);
      client.fake.on('POST', '/work-orders/*/labor', (_) => FakeResponse.ok({}));
      client.fake.on('POST', '/work-orders/wo1/parts/issues', (_) => const FakeResponse(201, {'part': {}}));
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.ok({'summary': {'version': 7}}));

      final report = await replay();

      expect(report.failed, 0);
      expect(await queue.count(), 0);
      expect(client.fake.maxInFlight, greaterThan(1), reason: 'different work orders are sent in parallel');
      expect(indexOf('POST', '/work-orders/wo1/parts/issues'), lessThan(indexOf('POST', '/work-orders/wo1/transitions')),
          reason: 'same work order: the issue is sent before DONE, in input order');
    });

    test('a refused issue stays isolated in its part group: the report and DONE of the work order still go',
        () async {
      await addWorkOrder('wo1');
      await issue('wo1', 'p1');
      await done('wo1', 5);
      await issue('wo1', 'p1'); // même pièce : bloquée derrière le refus
      client.fake.on('POST', '/work-orders/wo1/parts/issues', (_) => FakeResponse.problem(409, 'INSUFFICIENT_STOCK'));
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.ok({'summary': {'version': 7}}));

      final report = await replay();

      expect(report.sent, 1);
      expect(report.failed, 1);
      expect(client.fake.calls('POST', '/work-orders/wo1/transitions'), hasLength(1));
      expect(client.fake.calls('POST', '/work-orders/wo1/parts/issues'), hasLength(1),
          reason: 'the second issue of the same part waits behind the refused one');
      final left = await queue.ordered();
      expect(left.map((o) => o.state), [OperationState.failed, OperationState.pending]);
    });
  });

  test('ENF-12: 100 operations on 10 work orders at 100 ms per round trip are sent in less than 10 s', () async {
    for (var w = 0; w < 10; w++) {
      await addWorkOrder('wo$w');
      for (var k = 0; k < 10; k++) {
        await labor('wo$w', k);
      }
    }
    client.fake.latency = const Duration(milliseconds: 100);
    client.fake.on('POST', '/work-orders/*/labor', (_) => FakeResponse.ok({}));

    final watch = Stopwatch()..start();
    final report = await replay();
    watch.stop();

    expect(report.sent, 100);
    expect(watch.elapsed, lessThan(const Duration(seconds: 10)), reason: 'sequential would take 10 s');
    expect(client.fake.maxInFlight, maxParallelSendGroups);
    // Ordre de saisie conservé dans chaque OT.
    for (var w = 0; w < 10; w++) {
      final ids = client.fake.calls('POST', '/work-orders/wo$w/labor').map((r) => r.json['id']).toList();
      expect(ids, [for (var k = 0; k < 10; k++) 'wo$w-l$k']);
    }
  });

  group('frozen base (ADR 0015)', () {
    test('the transition sends the version read before the input, even after a download moved it', () async {
      await addWorkOrder('wo1', serverVersion: 5);
      await done('wo1', 5);
      // Téléchargement intermédiaire (OT rouvert au bureau entre-temps) : la version locale avance.
      await (db.update(db.workOrders)..where((t) => t.id.equals('wo1')))
          .write(const WorkOrdersCompanion(serverVersion: Value(9)));
      client.fake.on('POST', '/work-orders/wo1/transitions', (_) => FakeResponse.ok({'summary': {'version': 10}}));

      await replay();

      final body = client.fake.calls('POST', '/work-orders/wo1/transitions').single.json;
      expect(body['baseVersion'], 5);
      expect(body['version'], 5);
      expect(body['occurredAt'], '2026-12-08T08:45:00.000Z');
      expect(body['operationId'], isNotEmpty);
    });

    test('a conflict announced by X-Sync-Conflict is stored for the banner; the operation leaves the queue',
        () async {
      await addWorkOrder('wo1');
      await done('wo1', 5);
      client.fake.on('POST', '/work-orders/wo1/transitions',
          (_) => FakeResponse(200, {'summary': {'version': 8}}, {'x-sync-conflict': 'c9'}));

      await replay();

      expect(await queue.count(), 0, reason: 'accepted (2xx): the mobile input is kept by the server');
      final conflict = await db.select(db.syncConflicts).getSingle();
      expect(conflict.id, 'c9');
      expect(conflict.workOrderId, 'wo1');
      expect(conflict.status, 'OPEN');
    });
  });

  test('removed from the work order: a 404 is shown as "removed from this work order"', () async {
    await addWorkOrder('wo1', removedAt: DateTime.utc(2026, 12, 8, 9));
    await labor('wo1', 1);
    client.fake.on('POST', '/work-orders/wo1/labor', (_) => FakeResponse.problem(404, 'RESOURCE_NOT_FOUND'));

    await replay();

    final op = (await queue.ordered()).single;
    expect(op.state, OperationState.failed);
    expect(op.lastErrorCode, removedFromWorkOrder);
  });
}
