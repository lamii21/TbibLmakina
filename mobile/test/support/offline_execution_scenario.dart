import 'package:drift/drift.dart' show Value;
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';

import 'fakes.dart';
import 'harness.dart';

/// Scénario de recette de la phase 6b (ADR 0014), partagé par le test hôte (`test/integration/`) et le test
/// d'intégration sur appareil (`integration_test/`) : l'OT de CAS-TRN-03 est exécuté hors ligne jusqu'à
/// Terminé, puis la file part au retour du réseau. La sortie de pièce est refusée (stock consommé
/// entre-temps) : elle reste en échec dans l'écran Synchronisation sans bloquer le rapport ni Terminé.
Future<void> offlineExecutionScenario(WidgetTester tester) async {
  final h = Harness();
  await signedInTechnician(h);
  await h.db.into(h.db.equipmentItems).insert(EquipmentItemsCompanion.insert(
      id: 'e-trn', code: 'CAS-TRN-03', name: 'Tour bi-broche', status: 'UNDER_MAINTENANCE', family: const Value('CNC_LATHE')));
  await h.db.into(h.db.workOrders).insert(WorkOrdersCompanion.insert(
    id: 'w3', number: 'OT-2026-000003', title: 'Roulements de broche tour bi-broche', type: 'CORRECTIVE',
    priority: 'HIGH', status: 'IN_PROGRESS', equipmentId: 'e-trn', equipmentCode: 'CAS-TRN-03',
    equipmentName: 'Tour bi-broche', downtimeStart: Value(DateTime.utc(2026, 12, 8, 7)),
    allowedTransitionsJson: const Value('["WAITING_PARTS","DONE"]'), serverVersion: const Value(4)));
  for (final (id, type, code, label) in [('c1', 'CAUSE', 'WEAR', 'Usure'), ('r1', 'REMEDY', 'REPLACE', 'Remplacement')]) {
    await h.db.into(h.db.failureCodes).insert(FailureCodesCompanion.insert(id: id, type: type, code: code, labelFr: label));
  }
  await h.db.into(h.db.parts).insert(PartsCompanion.insert(
      id: 'p-rou', reference: 'ROU-7014', name: 'Roulement de broche 7014', unit: 'u', quantityAvailable: const Value(2)));
  await h.db.into(h.db.equipmentParts).insert(EquipmentPartsCompanion.insert(equipmentId: 'e-trn', partId: 'p-rou'));
  final server = _TechnicianServer(h.api);

  // Atelier sans réseau.
  h.api.offline = true;
  await h.pump(tester, locale: const Locale('fr'));
  await tester.tap(find.byKey(const Key('work-order-OT-2026-000003')));
  await h.settle(tester);
  expect(find.byKey(const Key('missing-DONE')), findsOneWidget);

  await tapInList(tester, h, const Key('timer-start'));
  await tapInList(tester, h, const Key('timer-stop'));
  await tapInList(tester, h, const Key('issue-part'));
  await tester.tap(find.byKey(const Key('issue-save')));
  await h.settle(tester);
  await tapInList(tester, h, const Key('report-CAUSE'));
  await tester.tap(find.text('WEAR · Usure').last);
  await h.settle(tester);
  await tapInList(tester, h, const Key('report-REMEDY'));
  await tester.tap(find.text('REPLACE · Remplacement').last);
  await h.settle(tester);
  await tester.enterText(find.byKey(const Key('report-text')), 'Roulements de broche remplacés, essais OK');
  await tapInList(tester, h, const Key('report-save'));
  await tapInList(tester, h, const Key('restart-now'));
  await tapInList(tester, h, const Key('photo-after'));
  await tester.tap(find.byKey(const Key('transition-DONE')));
  await h.settle(tester);
  await tester.tap(find.byKey(const Key('confirm-done')));
  await h.settle(tester);
  expect((await h.db.select(h.db.workOrders).getSingle()).status, 'DONE');
  expect(await h.queue.count(), 5);
  expect(server.api.calls('POST', '/work-orders/w3/transitions'), isEmpty);

  await tester.tap(find.byType(BackButton).last);
  await h.settle(tester);
  expect(find.text('5 en attente'), findsOneWidget);

  // Retour du réseau : « Synchroniser ».
  h.api.offline = false;
  await tester.tap(find.byKey(const Key('sync-indicator')));
  await h.settle(tester);
  await tester.tap(find.byKey(const Key('sync-now')));
  await h.settle(tester);

  expect(server.status, 'DONE');
  expect(server.api.calls('POST', '/work-orders/w3/labor'), hasLength(1));
  expect(server.api.calls('PUT', '/work-orders/w3/report').single.json['causeCodeId'], 'c1');
  expect(server.api.calls('POST', '/work-orders/w3/attachments'), hasLength(1));
  final transition = server.api.calls('POST', '/work-orders/w3/transitions').single.json;
  expect(transition['to'], 'DONE');
  expect(transition['baseVersion'], 4, reason: 'version read before the offline input, frozen in the queue (ADR 0015)');
  expect(transition['machineRestartedAt'], isNotNull);

  final left = await h.queue.ordered();
  expect([for (final op in left) op.type], [OperationType.stockIssue]);
  expect(left.single.state, OperationState.failed);
  expect(find.textContaining('Stock insuffisant'), findsOneWidget);
  // Le rapport accepté n'est pas écrasé par le téléchargement qui suit l'envoi.
  final wo = await h.db.select(h.db.workOrders).getSingle();
  expect(wo.status, 'DONE');
  expect(wo.serverVersion, 7);
  await h.dispose(tester);
}

/// API simulée : reçoit la file, puis sert le téléchargement incrémental qui suit.
class _TechnicianServer {
  _TechnicianServer(this.api) {
    api.on('GET', '/auth/me', (_) => FakeResponse.ok(meJson(permissions: technicianPermissions)));
    api.on('POST', '/auth/refresh', (_) => FakeResponse.ok(tokenResponse('access', 'refresh-2')));
    // Flux de synchro (ADR 0015) : complet sans curseur, puis l'OT modifié par la file.
    api.on('GET', '/sync/changes', (r) => FakeResponse.ok({
      'cursor': 'v1.${version + 1}',
      'full': r.query['cursor'] == null,
      'workOrders': [{'id': 'w3', 'status': status, 'version': version}],
      'removedWorkOrders': <String>[],
      'equipment': <Object>[],
      'removedEquipment': <String>[],
      'equipmentDetails': <String>[],
      'failureCodes': [
        {'id': 'c1', 'type': 'CAUSE', 'code': 'WEAR', 'labelFr': 'Usure'},
        {'id': 'r1', 'type': 'REMEDY', 'code': 'REPLACE', 'labelFr': 'Remplacement'},
      ],
      'removedFailureCodes': <String>[],
      'conflicts': <Object>[],
    }));
    api.on('GET', '/work-orders/w3', (_) => FakeResponse.ok(_detail()));
    api.on('GET', '/work-orders/w3/parts', (_) => FakeResponse.ok({'lines': []}));
    api.on('GET', '/equipment/e-trn/meters', (_) => FakeResponse.ok([]));
    api.on('GET', '/equipment/e-trn/documents', (_) => FakeResponse.ok([]));
    api.on('GET', '/equipment/e-trn/history', (_) => FakeResponse.ok({}));
    api.on('GET', '/equipment/e-trn/parts', (_) => FakeResponse.ok([]));
    api.on('POST', '/work-orders/w3/labor', (_) => _changed());
    api.on('POST', '/work-orders/w3/parts/issues', (_) => FakeResponse.problem(409, 'INSUFFICIENT_STOCK'));
    api.on('PUT', '/work-orders/w3/report', (_) => _changed());
    api.on('POST', '/work-orders/w3/attachments', (_) => const FakeResponse(201, {'id': 'a1'}));
    api.on('POST', '/work-orders/w3/transitions', (r) {
      status = r.json['to'] as String;
      return _changed();
    });
  }

  final FakeApi api;
  String status = 'IN_PROGRESS';
  int version = 4;

  FakeResponse _changed() {
    version++;
    return FakeResponse.ok(_detail());
  }

  Map<String, dynamic> _summary() => {
    'id': 'w3',
    'number': 'OT-2026-000003',
    'title': 'Roulements de broche tour bi-broche',
    'type': 'CORRECTIVE',
    'priority': 'HIGH',
    'status': status,
    'equipment': {'id': 'e-trn', 'code': 'CAS-TRN-03', 'name': 'Tour bi-broche', 'criticality': 'B'},
    'assignees': [{'id': 'u-imane', 'name': 'Imane Berrada', 'lead': true}],
    'downtimeStart': '2026-12-08T07:00:00Z',
    'version': version,
    'allowedTransitions': status == 'IN_PROGRESS' ? ['WAITING_PARTS', 'DONE'] : <String>[],
  };

  Map<String, dynamic> _detail() => {
    'summary': _summary(),
    'labor': [],
    'attachments': [],
    'tasks': {'total': 0, 'done': 0},
    'lockout': {'steps': []},
  };
}
