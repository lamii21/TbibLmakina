import 'dart:convert';

import '../../core/clock_skew.dart';
import '../local/database.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';
import 'pending_operation_queue.dart';

/// Contexte d'un rejeu : API, base, écart d'horloge et versions renvoyées par le serveur pendant ce rejeu.
class ReplayContext {
  ReplayContext(this.api, this.db, this.skew);

  final ApiClient api;
  final AppDatabase db;
  final ClockSkew skew;
  final Map<String, int> _versions = {};

  /// Version à envoyer pour un `PUT` : la dernière renvoyée par le serveur pendant ce rejeu (rapport puis
  /// transition sur le même OT), sinon la version de base enregistrée avec l'opération.
  int? versionFor(String entityKey, int? baseVersion) => _versions[entityKey] ?? baseVersion;

  void serverVersion(String entityKey, int? version) {
    if (version != null) _versions[entityKey] = version;
  }

  /// Horodatage saisi sur le téléphone, corrigé de l'écart d'horloge, au format ISO 8601 UTC.
  String? phoneTime(String? iso) => iso == null ? null : skew.correct(DateTime.parse(iso)).toIso8601String();
}

/// Envoie une opération ; lève [ApiError] si le serveur la refuse. Doit être rejouable sans doublon.
typedef OperationHandler = Future<void> Function(PendingOperation op, Map<String, dynamic> payload, ReplayContext ctx);

class ReplayReport {
  ReplayReport({this.sent = 0, this.failed = 0, this.stoppedOffline = false, this.sessionExpired = false});

  int sent;
  int failed;

  /// Réseau absent ou serveur en panne : le rejeu reprendra plus tard, rien n'est perdu.
  bool stoppedOffline;

  /// Refresh refusé : l'app redemande la connexion, la file est intacte.
  bool sessionExpired;
}

/// Rejoue la file dans l'ordre de saisie (ENF-03, ADR 0014 §2).
class OperationReplayer {
  OperationReplayer(this._queue, this._handlers);

  final PendingOperationQueue _queue;
  final Map<String, OperationHandler> _handlers;

  Future<ReplayReport> replay(ReplayContext ctx) async {
    final report = ReplayReport();
    final blocked = <String>{};
    for (final op in await _queue.ordered()) {
      if (op.state == OperationState.failed) {
        blocked.add(op.groupId);
        continue;
      }
      if (blocked.contains(op.groupId)) continue;
      final handler = _handlers[op.type];
      if (handler == null) {
        await _queue.markFailed(op, code: 'UNKNOWN_OPERATION', message: op.type);
        blocked.add(op.groupId);
        report.failed++;
        continue;
      }
      try {
        await handler(op, jsonDecode(op.payload) as Map<String, dynamic>, ctx);
        await _queue.complete(op.seq);
        report.sent++;
      } on ApiError catch (e) {
        if (e.isSessionExpired) {
          report.sessionExpired = true;
          return report;
        }
        if (e.isTransient) {
          await _queue.recordRetry(op, e.message ?? e.code);
          report.stoppedOffline = true;
          return report;
        }
        await _queue.markFailed(op, code: e.reason ?? e.code, message: e.message);
        blocked.add(op.groupId);
        report.failed++;
      }
    }
    return report;
  }
}
