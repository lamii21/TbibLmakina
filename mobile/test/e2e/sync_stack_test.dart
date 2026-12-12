// Bout en bout contre la vraie pile (ADR 0015), hors CI : lancé seulement si E2E_API_URL est défini, sur une
// pile avec les données de démo (`docker compose up -d`, API ≥ phase 7) :
//   E2E_API_URL=http://localhost:8080/api flutter test test/e2e
// Laisse dans la démo un OT « E2E synchro » (en cours, conflit tranché) ; `scripts/demo-reset` l'efface.
@Tags(['stack'])
library;

import 'dart:io';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/clock_skew.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/local/secret_store.dart';
import 'package:tbiblmakina/data/queue/handlers.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/remote/api_client.dart';
import 'package:tbiblmakina/data/repositories/auth_repository.dart';
import 'package:tbiblmakina/data/repositories/execution_repository.dart';
import 'package:tbiblmakina/data/sync/sync_service.dart';

import '../support/fakes.dart' show memoryDatabase;

const _password = 'Demo@2026!';

void main() {
  final baseUrl = Platform.environment['E2E_API_URL'];

  test('two technicians and the office on the real API: field conflict, removal from the work order', () async {
    final db = memoryDatabase();
    final queue = PendingOperationQueue(db);
    final skew = ClockSkew();
    final dio = createDio(baseUrl!, skew: skew);
    final tokens = SessionTokens(MemorySecretStore(), dio);
    final api = ApiClient(dio, tokens);
    final auth = AuthRepository(db: db, queue: queue, secrets: MemorySecretStore(), tokens: tokens, authDio: dio);
    final sync = SyncService(db: db, queue: queue, api: api, skew: skew, handlers: operationHandlers());
    final repo = ExecutionRepository(db, queue, AttachmentFiles(() async => Directory.systemTemp), skew);

    final imane = await auth.login('imane.berrada@atlas-demo.test', _password);
    final office = await _session(baseUrl, 'khadija.benjelloun@atlas-demo.test');
    final hamza = await _session(baseUrl, 'hamza.ouazzani@atlas-demo.test', mobile: true);
    final hamzaId = ((await hamza.get<Map<String, dynamic>>('/auth/me')).data!)['id'] as String;

    final machines = (await office.get<Map<String, dynamic>>('/equipment',
            queryParameters: {'siteId': imane.siteId, 'size': 100}))
        .data!['content'] as List;
    final machine = machines.cast<Map<String, dynamic>>().firstWhere((e) => e['criticality'] != 'A');
    final created = await office.post<Map<String, dynamic>>('/work-orders', data: {
      'equipmentId': machine['id'],
      'type': 'CORRECTIVE',
      'title': 'E2E synchro ${DateTime.now().toUtc().toIso8601String()}',
      'plannedStart': DateTime.now().toUtc().add(const Duration(hours: 2)).toIso8601String(),
      'estimatedMinutes': 30,
      'technicianIds': [imane.id, hamzaId],
    });
    final wo = (created.data!['summary'] as Map)['id'] as String;

    // 1. Premier téléchargement : complet, curseur rangé, l'OT est sur le téléphone.
    expect((await sync.sync()).pulled, isTrue);
    expect(await db.readState(SyncKeys.changesCursor), startsWith('v1.'));
    expect(await (db.select(db.workOrders)..where((t) => t.id.equals(wo))).getSingleOrNull(), isNotNull);

    // 2. Démarrage sur le téléphone, envoyé.
    await repo.transition(wo, 'IN_PROGRESS');
    expect((await sync.push()).failed, 0);

    // 3. Hors ligne, Imane écrit le compte rendu ; Hamza, en ligne, en écrit un autre entre-temps.
    await repo.saveReport(wo, actionReport: 'Joint du vérin changé (téléphone d\'Imane)');
    final version = ((await office.get<Map<String, dynamic>>('/work-orders/$wo')).data!['summary'] as Map)['version'];
    await hamza.put<Object?>('/work-orders/$wo/report',
        data: {'actionReport': 'Courroie retendue (Hamza)', 'version': version});

    // 4. Retour du réseau : la saisie part, le serveur garde la valeur de Hamza et ouvre un conflit.
    final outcome = await sync.sync();
    expect(outcome.report.failed, 0);
    expect(await queue.count(), 0);
    final local = await db.select(db.syncConflicts).getSingle();
    expect(local.kind, 'FIELD', reason: 'completed by the sync feed');
    expect(local.field, 'actionReport');
    final conflicts = (await office.get<Map<String, dynamic>>('/sync-conflicts',
            queryParameters: {'workOrderId': wo}))
        .data!['content'] as List;
    expect(conflicts, hasLength(1));
    final conflict = conflicts.single as Map<String, dynamic>;
    expect(conflict['mobileValue'], startsWith('Joint du vérin'));
    expect(conflict['serverValue'], 'Courroie retendue (Hamza)');

    // 5. Le responsable tranche et retire Imane de l'OT : il quitte son téléphone au téléchargement suivant.
    await office.post<Object?>('/sync-conflicts/${conflict['id']}/resolve',
        data: {'resolution': 'KEEP_SERVER', 'comment': 'E2E', 'version': conflict['version']});
    final current = ((await office.get<Map<String, dynamic>>('/work-orders/$wo')).data!['summary'] as Map)['version'];
    await office.put<Object?>('/work-orders/$wo/assignments',
        data: {'technicianIds': [hamzaId], 'version': current});
    expect((await sync.sync()).pulled, isTrue);
    expect(await (db.select(db.workOrders)..where((t) => t.id.equals(wo))).getSingleOrNull(), isNull);
    await db.close();
  }, skip: baseUrl == null ? 'E2E_API_URL not set (needs the Docker stack)' : false,
      timeout: const Timeout(Duration(minutes: 2)));
}

/// Session « web » (ou mobile) authentifiée par mot de passe.
Future<Dio> _session(String baseUrl, String email, {bool mobile = false}) async {
  final dio = Dio(BaseOptions(baseUrl: baseUrl, headers: {if (mobile) ...mobileClientHeader}));
  final login = await dio.post<Map<String, dynamic>>('/auth/login', data: {'email': email, 'password': _password});
  dio.options.headers['Authorization'] = 'Bearer ${login.data!['accessToken']}';
  return dio;
}
