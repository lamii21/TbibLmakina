import 'dart:async';
import 'dart:io';

import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:dio/dio.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:path_provider/path_provider.dart';

import '../core/clock_skew.dart';
import '../core/config.dart';
import '../core/work_order_state_machine.dart';
import '../data/local/camera.dart';
import '../data/local/database.dart';
import '../data/local/secret_store.dart';
import '../data/queue/handlers.dart';
import '../data/push/push_registration.dart';
import '../data/queue/pending_operation_queue.dart';
import '../data/remote/api_client.dart';
import '../data/repositories/auth_repository.dart';
import '../data/repositories/document_cache.dart';
import '../data/repositories/equipment_repository.dart';
import '../data/repositories/execution_repository.dart';
import '../data/repositories/settings_repository.dart';
import '../data/repositories/work_order_repository.dart';
import '../data/sync/sync_service.dart';

// Dépendances fournies au démarrage (main.dart) ou par les tests.

final databaseProvider = Provider<AppDatabase>((ref) => throw UnimplementedError('databaseProvider'));

final secretStoreProvider = Provider<SecretStore>((ref) => throw UnimplementedError('secretStoreProvider'));

/// Écart d'horloge, rechargé depuis `sync_state` au démarrage.
final clockSkewProvider = Provider<ClockSkew>((ref) => ClockSkew());

final settingsRepositoryProvider = Provider<SettingsRepository>(
  (ref) => SettingsRepository(),
);

/// Réglages chargés avant le premier écran.
final initialSettingsProvider = Provider<AppSettings>((ref) => const AppSettings());

final apiBaseUrlProvider = Provider<String>((ref) => AppConfig.apiBaseUrl);

/// Adaptateur HTTP (tests).
final httpAdapterProvider = Provider<HttpClientAdapter?>((ref) => null);

final nowProvider = Provider<DateTime Function()>((ref) => DateTime.now);

/// Caméra du scan QR (désactivée dans les tests de widgets : pas de plugin caméra).
final cameraScannerEnabledProvider = Provider<bool>((ref) => true);

// Réseau et session.

final _skewNotifierProvider = Provider<ValueNotifier<int>>((ref) {
  final notifier = ValueNotifier(0);
  ref.onDispose(notifier.dispose);
  return notifier;
});

Dio _dio(Ref ref) => createDio(
  ref.watch(apiBaseUrlProvider),
  skew: ref.watch(clockSkewProvider),
  onSkewChanged: () => ref.read(_skewNotifierProvider).value++,
  adapter: ref.watch(httpAdapterProvider),
);

final authDioProvider = Provider<Dio>(_dio);

final apiDioProvider = Provider<Dio>(_dio);

final sessionTokensProvider = Provider<SessionTokens>((ref) {
  final tokens = SessionTokens(ref.watch(secretStoreProvider), ref.watch(authDioProvider));
  tokens.onExpired = () => ref.read(sessionProvider.notifier).expired();
  return tokens;
});

final apiClientProvider = Provider<ApiClient>(
  (ref) => ApiClient(ref.watch(apiDioProvider), ref.watch(sessionTokensProvider)),
);

final queueProvider = Provider<PendingOperationQueue>((ref) => PendingOperationQueue(ref.watch(databaseProvider)));

final syncServiceProvider = Provider<SyncService>((ref) {
  final service = SyncService(
    db: ref.watch(databaseProvider),
    queue: ref.watch(queueProvider),
    api: ref.watch(apiClientProvider),
    skew: ref.watch(clockSkewProvider),
    handlers: operationHandlers(),
  );
  ref.onDispose(service.dispose);
  return service;
});

/// Notifications push facultatives : aucune source de jeton tant que Firebase n'est pas configuré.
final pushTokenSourceProvider = Provider<PushTokenSource>((ref) => const NoPushTokenSource());

final pushRegistrationProvider = Provider<PushRegistration>((ref) => PushRegistration(
  ref.watch(apiClientProvider),
  ref.watch(databaseProvider),
  ref.watch(pushTokenSourceProvider),
));

final authRepositoryProvider = Provider<AuthRepository>((ref) => AuthRepository(
  db: ref.watch(databaseProvider),
  queue: ref.watch(queueProvider),
  secrets: ref.watch(secretStoreProvider),
  tokens: ref.watch(sessionTokensProvider),
  authDio: ref.watch(authDioProvider),
));

final workOrderRepositoryProvider = Provider<WorkOrderRepository>(
  (ref) => WorkOrderRepository(ref.watch(databaseProvider)),
);

final equipmentRepositoryProvider = Provider<EquipmentRepository>((ref) => EquipmentRepository(
  ref.watch(databaseProvider),
  ref.watch(queueProvider),
  api: ref.watch(apiClientProvider),
  downloader: ref.watch(syncServiceProvider).downloader,
  now: ref.watch(nowProvider),
));

final photoSourceProvider = Provider<PhotoSource>((ref) => CameraPhotoSource());

/// Répertoire privé des photos et signatures en attente d'envoi (ADR 0014 §8).
final attachmentsDirectoryProvider = Provider<Future<Directory> Function()>((ref) => () async {
  final dir = Directory('${(await getApplicationSupportDirectory()).path}/attachments');
  if (!dir.existsSync()) dir.createSync(recursive: true);
  return dir;
});

final executionRepositoryProvider = Provider<ExecutionRepository>((ref) => ExecutionRepository(
  ref.watch(databaseProvider),
  ref.watch(queueProvider),
  AttachmentFiles(ref.watch(attachmentsDirectoryProvider)),
  ref.watch(clockSkewProvider),
  now: ref.watch(nowProvider),
));

final documentCacheProvider = Provider<DocumentCache>((ref) => DocumentCache(
  ref.watch(databaseProvider),
  ref.watch(apiClientProvider),
  () async {
    final dir = Directory('${(await getApplicationSupportDirectory()).path}/documents');
    if (!dir.existsSync()) dir.createSync(recursive: true);
    return dir;
  },
  maxBytes: AppConfig.documentCacheBytes,
));

// Session.

sealed class Session {
  const Session();
}

class SessionLoading extends Session {
  const SessionLoading();
}

class SignedOut extends Session {
  const SignedOut({this.expired = false});

  /// Le refresh token a expiré ou a été révoqué : on redemande la connexion, les saisies restent.
  final bool expired;
}

class SignedIn extends Session {
  const SignedIn(this.user);

  final LocalUser user;
}

class SessionController extends Notifier<Session> {
  @override
  Session build() {
    unawaited(_restore());
    return const SessionLoading();
  }

  /// Démarrage hors ligne possible : un refresh token présent suffit, il ne sera vérifié qu'au premier
  /// appel réseau.
  Future<void> _restore() async {
    final auth = ref.read(authRepositoryProvider);
    final owner = await auth.owner();
    if (owner != null && await auth.hasSession()) {
      state = SignedIn(owner);
      ref.read(syncTriggerProvider).syncSoon();
      unawaited(ref.read(pushRegistrationProvider).register());
    } else {
      state = const SignedOut();
    }
  }

  void signedIn(LocalUser user) {
    state = SignedIn(user);
    ref.read(syncTriggerProvider).syncSoon();
    unawaited(ref.read(pushRegistrationProvider).register());
  }

  void expired() {
    if (state is SignedIn || state is SessionLoading) state = const SignedOut(expired: true);
  }

  Future<void> logout() async {
    await ref.read(pushRegistrationProvider).unregister();
    await ref.read(authRepositoryProvider).logout();
    state = const SignedOut();
  }
}

final sessionProvider = NotifierProvider<SessionController, Session>(SessionController.new);

/// Utilisateur connecté (null hors session).
final currentUserProvider = Provider<LocalUser?>((ref) {
  final session = ref.watch(sessionProvider);
  return session is SignedIn ? session.user : null;
});

// Synchronisation.

/// Lance une synchro au démarrage, au retour du réseau et après une saisie (envoi seul).
class SyncTrigger {
  SyncTrigger(this._ref);

  final Ref _ref;

  bool get _signedIn => _ref.read(sessionProvider) is SignedIn;

  void syncSoon() {
    if (_signedIn) unawaited(_ref.read(syncServiceProvider).sync());
  }

  /// Après une saisie locale : tente l'envoi, sans attendre ni signaler l'absence de réseau.
  void pushSoon() {
    final service = _ref.read(syncServiceProvider);
    if (_signedIn && !service.isRunning) unawaited(service.push().then((_) {}, onError: (_) {}));
  }
}

final syncTriggerProvider = Provider<SyncTrigger>(SyncTrigger.new);

/// Surveille le réseau : à son retour, la file est envoyée.
final connectivityWatcherProvider = Provider<void>((ref) {
  final subscription = Connectivity().onConnectivityChanged.listen((results) {
    if (results.any((r) => r != ConnectivityResult.none)) ref.read(syncTriggerProvider).syncSoon();
  });
  ref.onDispose(subscription.cancel);
});

final pendingOperationsProvider = StreamProvider<List<PendingOperation>>(
  (ref) => ref.watch(queueProvider).watchOrdered(),
);

final _lastSyncAtProvider = StreamProvider<String?>(
  (ref) => ref.watch(databaseProvider).watchState(SyncKeys.lastSyncAt),
);

final _lastSyncErrorProvider = StreamProvider<String?>(
  (ref) => ref.watch(databaseProvider).watchState(SyncKeys.lastSyncError),
);

final syncRunningProvider = StreamProvider<bool>((ref) => ref.watch(syncServiceProvider).running);

final syncStatusProvider = Provider<SyncStatus>((ref) {
  ref.watch(_skewNotifierProvider);
  final ops = ref.watch(pendingOperationsProvider).value ?? const [];
  final lastSyncAt = ref.watch(_lastSyncAtProvider).value;
  return SyncStatus.from(
    ops,
    running: ref.watch(syncRunningProvider).value ?? false,
    lastSyncAt: lastSyncAt == null ? null : DateTime.tryParse(lastSyncAt),
    lastError: ref.watch(_lastSyncErrorProvider).value,
    clockSuspicious: ref.watch(clockSkewProvider).isSuspicious,
  );
});

// Réglages.

class SettingsController extends Notifier<AppSettings> {
  @override
  AppSettings build() => ref.watch(initialSettingsProvider);

  Future<void> update(AppSettings settings) async {
    state = settings;
    await ref.read(settingsRepositoryProvider).save(settings);
  }
}

final settingsProvider = NotifierProvider<SettingsController, AppSettings>(SettingsController.new);

// Données des écrans.

final myWorkOrdersProvider = StreamProvider<List<WorkOrder>>((ref) => ref.watch(workOrderRepositoryProvider).watchAll());

final workOrderProvider = StreamProvider.family<WorkOrder?, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watch(id),
);

final openConflictsProvider = StreamProvider.family<List<SyncConflictEntry>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchOpenConflicts(id),
);

final workOrderTasksProvider = StreamProvider.family<List<WorkOrderTask>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchTasks(id),
);

final workOrderLockoutProvider = StreamProvider.family<List<LockoutStep>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchLockout(id),
);

final workOrderLaborProvider = StreamProvider.family<List<LaborEntry>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchLabor(id),
);

final workOrderPartsProvider = StreamProvider.family<List<WorkOrderPart>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchParts(id),
);

final equipmentProvider = StreamProvider.family<EquipmentItem?, String>(
  (ref, id) => ref.watch(equipmentRepositoryProvider).watch(id),
);

final equipmentMetersProvider = StreamProvider.family<List<Meter>, String>(
  (ref, id) => ref.watch(equipmentRepositoryProvider).watchMeters(id),
);

final equipmentHistoryProvider = StreamProvider.family<List<EquipmentHistoryEntry>, String>(
  (ref, id) => ref.watch(equipmentRepositoryProvider).watchHistory(id),
);

final equipmentDocumentsProvider = StreamProvider.family<List<EquipmentDocument>, String>(
  (ref, id) => ref.watch(equipmentRepositoryProvider).watchDocuments(id),
);

final equipmentPartsProvider = StreamProvider.family<List<Part>, String>(
  (ref, id) => ref.watch(equipmentRepositoryProvider).watchParts(id),
);

final equipmentWorkOrdersProvider = StreamProvider.family<List<WorkOrder>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchForEquipment(id),
);

final failureCodesProvider = StreamProvider<List<FailureCode>>((ref) {
  final db = ref.watch(databaseProvider);
  return db.select(db.failureCodes).watch();
});

final workOrderAttachmentsProvider = StreamProvider.family<List<Attachment>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchAttachments(id),
);

final workOrderMovementsProvider = StreamProvider.family<List<StockMovement>, String>(
  (ref, id) => ref.watch(workOrderRepositoryProvider).watchPendingMovements(id),
);

/// Ce que l'écran d'exécution propose : transitions possibles, ce qui manque pour chacune, chronomètre.
class ExecutionView {
  const ExecutionView({required this.wo, required this.transitions, required this.missing, this.runningTimer});

  final WorkOrder wo;
  final List<String> transitions;
  final Map<String, List<TransitionPrecondition>> missing;
  final LaborEntry? runningTimer;
}

final executionViewProvider = Provider.family<ExecutionView?, String>((ref, id) {
  final wo = ref.watch(workOrderProvider(id)).value;
  if (wo == null) return null;
  final tasks = ref.watch(workOrderTasksProvider(id)).value ?? const <WorkOrderTask>[];
  final labor = ref.watch(workOrderLaborProvider(id)).value ?? const <LaborEntry>[];
  final ops = ref.watch(pendingOperationsProvider).value ?? const <PendingOperation>[];
  final group = OperationGroup.workOrder(id);
  final transitions = WorkOrderStateMachine.available(
    status: wo.status,
    serverAllowed: WorkOrderRepository.allowedTransitions(wo),
    localStatusChange: ops.any((o) => o.groupId == group && o.type == OperationType.workOrderTransition),
  );
  final snapshot = executionSnapshot(wo, tasks, labor, skew: ref.watch(clockSkewProvider), now: ref.watch(nowProvider)());
  return ExecutionView(
    wo: wo,
    transitions: transitions,
    missing: {for (final to in transitions) to: WorkOrderStateMachine.missing(wo.status, to, snapshot)},
    runningTimer: labor.where((l) => l.finishedAt == null).firstOrNull,
  );
});
