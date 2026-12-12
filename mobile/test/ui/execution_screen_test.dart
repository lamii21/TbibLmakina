import 'package:drift/drift.dart' show Value;
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/time.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';

import '../support/harness.dart';

void main() {
  setUpAll(initTimeZones);

  testWidgets('sync banners (ADR 0015): removed from the work order, and conflicts awaiting the manager, in French '
      'and Arabic', (tester) async {
    for (final locale in const [Locale('fr'), Locale('ar')]) {
      final h = Harness();
      await signedInTechnician(h);
      await h.db.into(h.db.workOrders).insert(WorkOrdersCompanion.insert(
        id: 'w3', number: 'OT-2026-000003', title: 'Roulements de broche tour bi-broche', type: 'CORRECTIVE',
        priority: 'HIGH', status: 'IN_PROGRESS', equipmentId: 'e-trn', equipmentCode: 'CAS-TRN-03',
        equipmentName: 'Tour bi-broche', removedAt: Value(DateTime.utc(2026, 12, 8, 9))));
      for (final id in ['c1', 'c2']) {
        await h.db.into(h.db.syncConflicts).insert(SyncConflictsCompanion.insert(
            id: id, workOrderId: 'w3', kind: const Value('FIELD'), seenAt: DateTime.utc(2026, 12, 8, 10)));
      }
      await h.db.into(h.db.syncConflicts).insert(SyncConflictsCompanion.insert(
          id: 'c3', workOrderId: 'w3', status: const Value('RESOLVED'), seenAt: DateTime.utc(2026, 12, 8, 10)));
      h.api.offline = true;
      await h.pump(tester, locale: locale);

      await tester.tap(find.byKey(const Key('work-order-OT-2026-000003')));
      await h.settle(tester);

      expect(find.byKey(const Key('removed-banner')), findsOneWidget);
      expect(find.byKey(const Key('conflict-banner')), findsOneWidget);
      if (locale.languageCode == 'fr') {
        expect(find.textContaining('retiré de cet OT'), findsOneWidget);
        expect(find.textContaining('2 saisies attendent la décision du responsable'), findsOneWidget,
            reason: 'only the open conflicts are counted');
      } else {
        expect(find.textContaining('تم سحبك'), findsOneWidget);
      }
      await h.dispose(tester);
    }
  });

  testWidgets('CAS-TRN-03 offline: DONE stays disabled with what is missing, then the whole report is queued',
      (tester) async {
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
    h.api.offline = true;
    await h.pump(tester, locale: const Locale('fr'));

    await tester.tap(find.byKey(const Key('work-order-OT-2026-000003')));
    await h.settle(tester);

    expect(find.byKey(const Key('missing-DONE')), findsOneWidget);
    expect(find.textContaining('Le compte rendu'), findsOneWidget);
    expect(find.textContaining("L'heure de remise en marche"), findsOneWidget);
    expect(enabled(tester, const Key('transition-DONE')), isFalse);
    expect(enabled(tester, const Key('transition-WAITING_PARTS')), isTrue);
    expectMinTouch(tester, find.byKey(const Key('transition-DONE')));

    await tapInList(tester, h, const Key('timer-start'));
    expect(find.byKey(const Key('timer-stop')), findsOneWidget);
    expect(find.textContaining('Arrêter le chronomètre'), findsWidgets, reason: 'running timer blocks DONE');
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

    expect(find.byKey(const Key('missing-DONE')), findsNothing);
    expect(enabled(tester, const Key('transition-DONE')), isTrue);
    await tester.tap(find.byKey(const Key('transition-DONE')));
    await h.settle(tester);
    await tester.tap(find.byKey(const Key('confirm-done')));
    await h.settle(tester);

    final wo = await h.db.select(h.db.workOrders).getSingle();
    expect(wo.status, 'DONE');
    expect([for (final op in await h.queue.ordered()) op.type], [
      OperationType.laborAdd,
      OperationType.stockIssue,
      OperationType.workOrderReport,
      OperationType.attachmentUpload,
      OperationType.workOrderTransition,
    ]);
    expect(find.text('5 en attente'), findsNothing, reason: 'detail screen has no indicator');
    await h.dispose(tester);
  });

  testWidgets('lockout of a criticality A machine in Arabic: start only after steps, proof photo and validation',
      (tester) async {
    final h = Harness();
    await signedInTechnician(h);
    await h.db.into(h.db.workOrders).insert(WorkOrdersCompanion.insert(
      id: 'w9', number: 'OT-2026-000009', title: 'Contrôle sécurité mensuel', type: 'PREVENTIVE', priority: 'HIGH',
      status: 'PLANNED', equipmentId: 'e-prs', equipmentCode: 'CAS-PRS-02', equipmentName: 'Presse 250 t',
      equipmentCriticality: const Value('A'), lotoRequired: const Value(true),
      allowedTransitionsJson: const Value('["IN_PROGRESS"]'), serverVersion: const Value(1)));
    for (final i in [0, 1]) {
      await h.db.into(h.db.lockoutSteps).insert(LockoutStepsCompanion.insert(
          id: 's$i', workOrderId: 'w9', position: i, labelFr: 'Étape $i', labelAr: Value('الخطوة $i')));
    }
    h.api.offline = true;
    await h.pump(tester, locale: const Locale('ar'));

    await tester.tap(find.byKey(const Key('work-order-OT-2026-000009')));
    await h.settle(tester);
    expect(find.byKey(const Key('missing-IN_PROGRESS')), findsOneWidget);
    expect(find.textContaining('إقفال مُصادَق عليه'), findsOneWidget);
    expect(enabled(tester, const Key('transition-IN_PROGRESS')), isFalse);
    expect(enabled(tester, const Key('lockout-validate')), isFalse);

    await tapInList(tester, h, const Key('lockout-step-0'));
    await tapInList(tester, h, const Key('lockout-step-1'));
    await tapInList(tester, h, const Key('lockout-proof'));
    expect(enabled(tester, const Key('lockout-validate')), isTrue);
    await tapInList(tester, h, const Key('lockout-validate'));

    expect(enabled(tester, const Key('transition-IN_PROGRESS')), isTrue);
    await tester.tap(find.byKey(const Key('transition-IN_PROGRESS')));
    await h.settle(tester);

    expect((await h.db.select(h.db.workOrders).getSingle()).status, 'IN_PROGRESS');
    expect([for (final op in await h.queue.ordered()) op.type], [
      OperationType.lockoutStep,
      OperationType.lockoutStep,
      OperationType.attachmentUpload,
      OperationType.lockoutComplete,
      OperationType.workOrderTransition,
    ]);
    expect(Directionality.of(tester.element(find.byKey(const Key('transition-WAITING_PARTS')))), TextDirection.rtl);
    await h.dispose(tester);
  });

  testWidgets('quick work request from the machine record, offline, with a photo', (tester) async {
    final h = Harness();
    await signedInTechnician(h);
    await h.db.into(h.db.equipmentItems).insert(EquipmentItemsCompanion.insert(
        id: 'e-prs', code: 'CAS-PRS-03', name: 'Presse 160 t', status: 'RUNNING', qrToken: const Value('QrTokenPRS03xyz')));
    h.api.offline = true;
    await h.pump(tester, locale: const Locale('fr'));

    await tester.tap(find.byKey(const Key('open-scan')));
    await h.settle(tester);
    await tester.tap(find.byKey(const Key('manual-entry')));
    await h.settle(tester);
    await tester.enterText(find.byKey(const Key('manual-qr')), 'CAS-PRS-03');
    await tester.tap(find.byKey(const Key('manual-qr-submit')));
    await h.settle(tester);

    await tester.tap(find.byKey(const Key('report-failure')));
    await h.settle(tester);
    await tapInList(tester, h, const Key('wr-send'));
    expect(find.text('Champ obligatoire'), findsOneWidget);

    await tester.enterText(find.byKey(const Key('wr-description')), 'Glissière qui grince, graissage insuffisant');
    await tester.tap(find.byKey(const Key('urgency-HIGH')));
    await tester.tap(find.byKey(const Key('wr-stopped')));
    await h.settle(tester);
    await tapInList(tester, h, const Key('wr-photo'));
    expect(find.textContaining('1/5'), findsOneWidget);
    await tapInList(tester, h, const Key('wr-send'));

    expect(find.text('Dossier médical'), findsOneWidget);
    expect(find.textContaining('DI enregistrée'), findsOneWidget);
    final request = await h.db.select(h.db.workRequests).getSingle();
    expect(request.urgency, 'HIGH');
    expect(request.equipmentStopped, isTrue);
    expect([for (final op in await h.queue.ordered()) op.type],
        [OperationType.workRequestCreate, OperationType.workRequestPhoto]);
    expect((await h.db.select(h.db.equipmentItems).getSingle()).status, 'DOWN');
    await h.dispose(tester);
  });
}
