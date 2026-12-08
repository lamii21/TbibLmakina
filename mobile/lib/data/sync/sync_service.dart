import 'dart:async';

import '../../core/clock_skew.dart';
import '../local/database.dart';
import '../queue/operation_replayer.dart';
import '../queue/pending_operation_queue.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';
import 'downloader.dart';

/// Résultat d'une synchronisation.
class SyncOutcome {
  const SyncOutcome({required this.report, this.pulled = false, this.errorCode});

  final ReplayReport report;

  /// Le téléchargement a abouti : les données locales sont à jour.
  final bool pulled;

  /// `NETWORK`, `SESSION_EXPIRED` ou code de l'API ; null si tout s'est bien passé.
  final String? errorCode;

  bool get sessionExpired => report.sessionExpired || errorCode == ApiError.sessionExpired;

  bool get offline => report.stoppedOffline || errorCode == ApiError.network;
}

/// Synchronisation de la phase 6 (ADR 0014 §3) : envoi de la file dans l'ordre, puis téléchargement du
/// périmètre. Une seule synchro à la fois. Aucun chemin d'erreur ne vide la file ni la base.
class SyncService {
  SyncService({
    required this._db,
    required this._queue,
    required this._api,
    required this._skew,
    required Map<String, OperationHandler> handlers,
    Downloader? downloader,
    DateTime Function()? now,
  }) : _replayer = OperationReplayer(_queue, handlers),
       _downloader = downloader ?? Downloader(_api, _db, _queue),
       _now = now ?? DateTime.now;

  final AppDatabase _db;
  final PendingOperationQueue _queue;
  final ApiClient _api;
  final ClockSkew _skew;
  final OperationReplayer _replayer;
  final Downloader _downloader;
  final DateTime Function() _now;

  Future<SyncOutcome>? _running;
  final _runningController = StreamController<bool>.broadcast();

  bool get isRunning => _running != null;

  Stream<bool> get running => _runningController.stream;

  Downloader get downloader => _downloader;

  Future<SyncOutcome> sync() {
    final current = _running;
    if (current != null) return current;
    _runningController.add(true);
    final future = _run().whenComplete(() {
      _running = null;
      _runningController.add(false);
    });
    _running = future;
    return future;
  }

  /// Envoie seulement la file (après une saisie, si le réseau est là).
  Future<ReplayReport> push() async {
    final report = await _replayer.replay(ReplayContext(_api, _db, _skew));
    await saveClockOffset();
    return report;
  }

  Future<SyncOutcome> _run() async {
    final report = await _replayer.replay(ReplayContext(_api, _db, _skew));
    if (report.sessionExpired || report.stoppedOffline) {
      await _finish(report.sessionExpired ? ApiError.sessionExpired : ApiError.network);
      return SyncOutcome(report: report, errorCode: report.sessionExpired ? ApiError.sessionExpired : ApiError.network);
    }
    try {
      await _downloader.pull();
      await _db.writeState(SyncKeys.lastSyncAt, _now().toUtc().toIso8601String());
      await _finish(null);
      return SyncOutcome(report: report, pulled: true);
    } on ApiError catch (e) {
      await _finish(e.code);
      return SyncOutcome(report: report, errorCode: e.code);
    }
  }

  Future<void> _finish(String? errorCode) async {
    await _db.writeState(SyncKeys.lastSyncError, errorCode);
    await saveClockOffset();
  }

  /// Écart d'horloge gardé entre deux lancements (une saisie hors ligne au démarrage reste corrigée).
  Future<void> saveClockOffset() =>
      _db.writeState(SyncKeys.clockOffsetMs, _skew.offset.inMilliseconds.toString());

  Future<int> pendingCount() => _queue.count();

  Future<void> dispose() => _runningController.close();
}

/// Couleur de l'indicateur de synchro (écran « Mes OT du jour »).
enum SyncHealth { upToDate, pending, error }

class SyncStatus {
  const SyncStatus({
    this.pending = 0,
    this.failed = 0,
    this.running = false,
    this.lastSyncAt,
    this.lastError,
    this.clockSuspicious = false,
  });

  final int pending;
  final int failed;
  final bool running;
  final DateTime? lastSyncAt;
  final String? lastError;
  final bool clockSuspicious;

  /// Rouge : une opération refusée par le serveur, ou la dernière synchro a échoué hors réseau (session
  /// expirée, erreur serveur). Orange : des saisies attendent le réseau. Vert : tout est envoyé.
  SyncHealth get health {
    if (failed > 0) return SyncHealth.error;
    if (lastError != null && lastError != ApiError.network) return SyncHealth.error;
    if (pending > 0) return SyncHealth.pending;
    return SyncHealth.upToDate;
  }

  static SyncStatus from(List<PendingOperation> ops, {bool running = false, DateTime? lastSyncAt, String? lastError,
      bool clockSuspicious = false}) {
    final failed = ops.where((o) => o.state == OperationState.failed).length;
    return SyncStatus(
      pending: ops.length - failed,
      failed: failed,
      running: running,
      lastSyncAt: lastSyncAt,
      lastError: lastError,
      clockSuspicious: clockSuspicious,
    );
  }
}
