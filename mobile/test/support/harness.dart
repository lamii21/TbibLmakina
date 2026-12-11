import 'dart:io';

import 'package:drift/drift.dart' show Value;
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/app/app.dart';
import 'package:tbiblmakina/app/providers.dart';
import 'package:tbiblmakina/data/local/camera.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/local/secret_store.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/repositories/settings_repository.dart';
import 'package:tbiblmakina/data/sync/downloader.dart';
import 'package:tbiblmakina/theme.dart';

import 'fakes.dart';

/// Appareil photo simulé : écrit un petit JPEG dans un répertoire temporaire.
class FakePhotoSource implements PhotoSource {
  FakePhotoSource(this.directory);

  final Directory directory;
  int taken = 0;

  @override
  Future<String?> take() async {
    final file = File('${directory.path}/camera-${taken++}.jpg')
      ..writeAsBytesSync([0xFF, 0xD8, 0xFF, 0xE0, 0, 0, 0xFF, 0xD9]);
    return file.path;
  }
}

class MemorySettingsRepository extends SettingsRepository {
  AppSettings saved = const AppSettings();

  @override
  Future<AppSettings> load() async => saved;

  @override
  Future<void> save(AppSettings settings) async => saved = settings;
}

class Harness {
  Harness() : db = memoryDatabase(), secrets = MemorySecretStore(), api = FakeApi() {
    files = Directory.systemTemp.createTempSync('tbl-ui-');
    photos = FakePhotoSource(Directory('${files.path}/camera')..createSync());
  }

  late final Directory files;
  late final FakePhotoSource photos;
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
        photoSourceProvider.overrideWithValue(photos),
        attachmentsDirectoryProvider.overrideWithValue(() async => Directory('${files.path}/attachments')..createSync(recursive: true)),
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
    try {
      files.deleteSync(recursive: true);
    } on FileSystemException {
      // Windows garde parfois un fichier verrouillé quelques instants.
    }
  }
}

void expectMinTouch(WidgetTester tester, Finder finder) {
  final size = tester.getSize(finder);
  expect(size.height, greaterThanOrEqualTo(AppTheme.minTouch), reason: '$finder is ${size.height} high');
}


const technicianPermissions = [
  'EQUIPMENT_READ',
  'METER_READING_CREATE',
  'WORK_REQUEST_CREATE',
  'WORK_ORDER_READ_ASSIGNED',
  'WORK_ORDER_UPDATE_ASSIGNED',
  'STOCK_READ',
  'STOCK_ISSUE',
];

/// Imane, technicienne, avec les droits réels du rôle (sortie de pièce, DI).
Future<void> signedInTechnician(Harness h) async {
  await h.signedInAsImane();
  await h.db.into(h.db.localUsers).insertOnConflictUpdate(localUserFromMe(meJson(permissions: technicianPermissions)));
}

/// Fait défiler la liste de l'écran affiché (les écrans précédents restent dans l'arbre) puis touche.
Future<void> tapInList(WidgetTester tester, Harness h, Key key) async {
  // Un SnackBar flottant d'une saisie précédente peut recouvrir le bas de la liste.
  for (final messenger in tester.stateList<ScaffoldMessengerState>(find.byType(ScaffoldMessenger))) {
    messenger.removeCurrentSnackBar();
  }
  await tester.pump();
  final finder = find.byKey(key);
  final list = [const Key('work-order-list'), const Key('work-request-list')]
      .map(find.byKey)
      .firstWhere((f) => f.evaluate().isNotEmpty);
  await tester.scrollUntilVisible(finder, 150,
      scrollable: find.descendant(of: list, matching: find.byType(Scrollable)).first);
  await tester.pump();
  await tester.tap(finder);
  await h.settle(tester);
}

bool enabled(WidgetTester tester, Key key) => tester.widget<ButtonStyleButton>(find.byKey(key)).onPressed != null;
