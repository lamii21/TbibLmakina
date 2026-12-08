import 'package:drift/drift.dart' show Value;
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/app/app.dart';
import 'package:tbiblmakina/app/providers.dart';
import 'package:tbiblmakina/core/time.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/local/secret_store.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/repositories/settings_repository.dart';
import 'package:tbiblmakina/data/sync/downloader.dart';
import 'package:tbiblmakina/theme.dart';

import '../support/fakes.dart';

class MemorySettingsRepository extends SettingsRepository {
  AppSettings saved = const AppSettings();

  @override
  Future<AppSettings> load() async => saved;

  @override
  Future<void> save(AppSettings settings) async => saved = settings;
}

class Harness {
  Harness() : db = memoryDatabase(), secrets = MemorySecretStore(), api = FakeApi();

  final AppDatabase db;
  final MemorySecretStore secrets;
  final FakeApi api;
  final now = DateTime.utc(2026, 12, 8, 12);

  PendingOperationQueue get queue => PendingOperationQueue(db);

  /// Imane est propriétaire de la base et a une session (refresh token) : démarrage direct sur ses OT.
  Future<void> signedInAsImane() async {
    await db.into(db.localUsers).insert(localUserFromMe(meJson()));
    await db.writeState(SyncKeys.ownerUserId, 'u-imane');
    await db.writeState(SyncKeys.ownerName, 'Imane Berrada');
    await secrets.write(SecretKeys.refreshToken, 'refresh-imane');
  }

  Future<void> addWorkOrder(String id, String number, {String priority = 'MEDIUM', String status = 'PLANNED',
      DateTime? planned}) async {
    await db.into(db.workOrders).insert(WorkOrdersCompanion.insert(
      id: id,
      number: number,
      title: 'Travail $number',
      type: 'CORRECTIVE',
      priority: priority,
      status: status,
      equipmentId: 'e-trn',
      equipmentCode: 'CAS-TRN-03',
      equipmentName: 'Tour bi-broche',
      plannedStart: Value(planned),
    ));
  }

  Future<void> pump(WidgetTester tester, {Locale? locale}) async {
    final settings = MemorySettingsRepository()..saved = AppSettings(locale: locale);
    await tester.pumpWidget(ProviderScope(
      overrides: [
        databaseProvider.overrideWithValue(db),
        secretStoreProvider.overrideWithValue(secrets),
        httpAdapterProvider.overrideWithValue(api),
        apiBaseUrlProvider.overrideWithValue('http://test/api'),
        settingsRepositoryProvider.overrideWithValue(settings),
        initialSettingsProvider.overrideWithValue(settings.saved),
        nowProvider.overrideWithValue(() => now),
        cameraScannerEnabledProvider.overrideWithValue(false),
      ],
      child: const TbibLmakinaApp(watchConnectivity: false),
    ));
    await settle(tester);
  }

  /// Laisse passer les requêtes simulées et les flux drift, sans attendre les animations infinies.
  Future<void> settle(WidgetTester tester) async {
    for (var i = 0; i < 20; i++) {
      await tester.runAsync(() => Future<void>.delayed(const Duration(milliseconds: 5)));
      await tester.pump(const Duration(milliseconds: 50));
    }
  }

  Future<void> dispose(WidgetTester tester) async {
    await tester.pumpWidget(const SizedBox());
    await tester.pump(const Duration(seconds: 1));
    await tester.runAsync(db.close);
  }
}

void expectMinTouch(WidgetTester tester, Finder finder) {
  final size = tester.getSize(finder);
  expect(size.height, greaterThanOrEqualTo(AppTheme.minTouch), reason: '$finder is ${size.height} high');
}

void main() {
  setUpAll(initTimeZones);

  testWidgets('login screen in French with 56 dp targets, then in Arabic, right to left', (tester) async {
    final h = Harness();
    await h.pump(tester, locale: const Locale('fr'));

    expect(find.text('Connexion technicien'), findsOneWidget);
    expectMinTouch(tester, find.byKey(const Key('login-submit')));
    expectMinTouch(tester, find.byKey(const Key('login-email')));

    await tester.tap(find.text('العربية'));
    await h.settle(tester);

    expect(find.text('دخول التقني'), findsOneWidget);
    expect(Directionality.of(tester.element(find.byKey(const Key('login-submit')))), TextDirection.rtl);
    await h.dispose(tester);
  });

  testWidgets('another technician is refused with the name, the count and what to do', (tester) async {
    final h = Harness();
    await h.db.writeState(SyncKeys.ownerUserId, 'u-imane');
    await h.db.writeState(SyncKeys.ownerName, 'Imane Berrada');
    await h.queue.enqueue(type: 'METER_READING_CREATE', entityType: 'MeterReading', entityId: 'r1', groupId: 'meter:m1', payload: {});
    h.api.on('POST', '/auth/login', (_) => FakeResponse.ok(tokenResponse('a', 'refresh-karim')));
    h.api.on('GET', '/auth/me', (_) => FakeResponse.ok(meJson(id: 'u-karim', firstName: 'Karim', lastName: 'Alaoui')));
    h.api.on('POST', '/auth/logout', (_) => const FakeResponse(204));
    await h.pump(tester, locale: const Locale('fr'));

    await tester.enterText(find.byKey(const Key('login-email')), 'karim@atlas-demo.test');
    await tester.enterText(find.byKey(const Key('login-password')), 'Demo@2026!');
    await tester.tap(find.byKey(const Key('login-submit')));
    await h.settle(tester);

    final message = tester.widget<Text>(find.descendant(of: find.byKey(const Key('login-error')), matching: find.byType(Text)));
    expect(message.data, contains('Imane Berrada'));
    expect(message.data, contains('une saisie'));
    expect(message.data, contains('Demandez à Imane Berrada de se reconnecter'));
    expect(await h.queue.count(), 1);
    await h.dispose(tester);
  });

  testWidgets('my work orders: sorted by priority, orange indicator with the pending count while offline',
      (tester) async {
    final h = Harness();
    await h.signedInAsImane();
    await h.addWorkOrder('w1', 'OT-2026-000001', priority: 'LOW', planned: DateTime.utc(2026, 12, 8, 9));
    await h.addWorkOrder('w2', 'OT-2026-000002', priority: 'CRITICAL', planned: DateTime.utc(2026, 12, 8, 15));
    await h.addWorkOrder('w3', 'OT-2026-000003', planned: DateTime.utc(2026, 12, 10, 9));
    await h.queue.enqueue(type: 'METER_READING_CREATE', entityType: 'MeterReading', entityId: 'r1', groupId: 'meter:m1', payload: {});
    h.api.offline = true;
    await h.pump(tester, locale: const Locale('fr'));

    expect(find.text('Mes OT du jour'), findsOneWidget);
    final critical = tester.getTopLeft(find.byKey(const Key('work-order-OT-2026-000002')));
    final low = tester.getTopLeft(find.byKey(const Key('work-order-OT-2026-000001')));
    expect(critical.dy, lessThan(low.dy));
    expect(find.text('À venir'), findsOneWidget);
    expect(find.text('1 en attente'), findsOneWidget);
    expectMinTouch(tester, find.byKey(const Key('sync-indicator')));
    expectMinTouch(tester, find.byKey(const Key('open-scan')));

    await tester.tap(find.byKey(const Key('work-order-OT-2026-000002')));
    await h.settle(tester);
    expect(find.text('Travail OT-2026-000002'), findsOneWidget);
    await h.dispose(tester);
  });

  testWidgets('an expired session asks to log in again and keeps the pending operations', (tester) async {
    final h = Harness();
    await h.signedInAsImane();
    await h.queue.enqueue(type: 'METER_READING_CREATE', entityType: 'MeterReading', entityId: 'r1', groupId: 'meter:m1',
        payload: {'id': 'r1', 'meterId': 'm1', 'value': 5, 'readAt': '2026-12-08T10:00:00.000Z'});
    h.api.on('POST', '/auth/refresh', (_) => FakeResponse.problem(401, 'REFRESH_TOKEN_EXPIRED'));
    await h.pump(tester, locale: const Locale('fr'));

    expect(find.byKey(const Key('session-expired')), findsOneWidget);
    expect(find.textContaining('votre saisie en attente sera envoyée'), findsOneWidget);
    expect(await h.queue.count(), 1);
    expect(await h.db.readState(SyncKeys.ownerUserId), 'u-imane');
    await h.dispose(tester);
  });

  testWidgets('equipment sheet: a meter reading is saved locally and queued while offline', (tester) async {
    final h = Harness();
    await h.signedInAsImane();
    await h.db.into(h.db.equipmentItems).insert(EquipmentItemsCompanion.insert(
        id: 'e-trn', code: 'CAS-TRN-03', name: 'Tour bi-broche', status: 'DOWN', criticality: const Value('B')));
    await h.db.into(h.db.meters).insert(MetersCompanion.insert(
        id: 'm1', equipmentId: 'e-trn', name: 'Heures de marche', kind: 'COUNTER', unit: 'h', currentValue: const Value(1200)));
    await h.addWorkOrder('w1', 'OT-2026-000001', status: 'IN_PROGRESS');
    h.api.offline = true;
    await h.pump(tester, locale: const Locale('ar'));

    await tester.tap(find.byKey(const Key('work-order-OT-2026-000001')));
    await h.settle(tester);
    await tester.tap(find.byKey(const Key('open-equipment')));
    await h.settle(tester);
    expect(find.text('الملف الطبي'), findsOneWidget);

    await tester.tap(find.byKey(const Key('record-reading-m1')));
    await h.settle(tester);
    await tester.enterText(find.byKey(const Key('reading-value')), '1100');
    await tester.tap(find.byKey(const Key('reading-save')));
    await h.settle(tester);
    expect(find.textContaining('العداد لا يتراجع'), findsOneWidget);

    await tester.enterText(find.byKey(const Key('reading-value')), '1234.5');
    await tester.tap(find.byKey(const Key('reading-save')));
    await h.settle(tester);

    final ops = await h.queue.ordered();
    expect(ops.single.type, 'METER_READING_CREATE');
    expect((await h.db.select(h.db.meters).getSingle()).currentValue, 1234.5);
    await h.dispose(tester);
  });

  testWidgets('scan offline: an unknown QR is refused, then the machine code typed by hand opens its record',
      (tester) async {
    final h = Harness();
    await h.signedInAsImane();
    await h.db.into(h.db.equipmentItems).insert(EquipmentItemsCompanion.insert(
        id: 'e-prs', code: 'CAS-PRS-02', name: 'Presse 250 t', status: 'RUNNING', qrToken: const Value('QrTokenPRS02xyz')));
    h.api.offline = true;
    await h.pump(tester, locale: const Locale('fr'));

    await tester.tap(find.byKey(const Key('open-scan')));
    await h.settle(tester);

    await tester.tap(find.byKey(const Key('manual-entry')));
    await h.settle(tester);
    await tester.enterText(find.byKey(const Key('manual-qr')), 'http://192.168.1.20:3000/q/UnknownToken123');
    await tester.tap(find.byKey(const Key('manual-qr-submit')));
    await h.settle(tester);
    expect(find.textContaining('Machine inconnue sur ce téléphone'), findsOneWidget);

    await tester.tap(find.byKey(const Key('manual-entry')));
    await h.settle(tester);
    await tester.enterText(find.byKey(const Key('manual-qr')), 'cas-prs-02');
    await tester.tap(find.byKey(const Key('manual-qr-submit')));
    await h.settle(tester);
    expect(find.text('Dossier médical'), findsOneWidget);
    expect(find.text('Presse 250 t'), findsOneWidget);
    await h.dispose(tester);
  });
}
