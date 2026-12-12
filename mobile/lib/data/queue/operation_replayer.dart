import 'dart:convert';

import '../../core/clock_skew.dart';
import '../local/database.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';
import 'pending_operation_queue.dart';

/// Contexte d'un rejeu : API, base locale et écart d'horloge. Les versions acquittées par le serveur sont
/// écrites dans la base locale par les gestionnaires (`server_version`) : elles valent d'un rejeu à l'autre,
/// même si une coupure interrompt le rejeu entre le rapport et la transition d'un même OT.
class ReplayContext {
  ReplayContext(this.api, this.db, this.skew);

  final ApiClient api;
  final AppDatabase db;
  final ClockSkew skew;

  /// Horodatage saisi sur le téléphone, corrigé de l'écart d'horloge, au format ISO 8601 UTC.
  String? phoneTime(Object? iso) => iso is String ? skew.correct(DateTime.parse(iso)).toIso8601String() : null;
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

/// Nombre de groupes d'envoi envoyés en même temps (ENF-12, ADR 0015).
const maxParallelSendGroups = 4;

/// Rejoue la file (ENF-03, ADR 0014 §2, ADR 0015). Les opérations d'un même groupe d'envoi (un OT, pièces
/// comprises) partent une à une dans l'ordre de saisie ; au plus [maxParallelSendGroups] groupes d'envoi
/// avancent en même temps. Un refus bloque la suite de son groupe de blocage seulement : une sortie de pièce
/// refusée (`part:<id>`) n'empêche ni le rapport ni le passage à Terminé du même OT.
class OperationReplayer {
  OperationReplayer(this._queue, this._handlers, {this.parallelism = maxParallelSendGroups});

  final PendingOperationQueue _queue;
  final Map<String, OperationHandler> _handlers;
  final int parallelism;

  Future<ReplayReport> replay(ReplayContext ctx) async {
    final report = ReplayReport();
    final blocked = <String>{};
    final lanes = <String, List<PendingOperation>>{};
    for (final op in await _queue.ordered()) {
      lanes.putIfAbsent(op.effectiveSendGroup, () => []).add(op);
    }
    final pendingLanes = lanes.values.iterator;
    var stop = false;

    Future<void> runLane(List<PendingOperation> lane) async {
      for (final op in lane) {
        if (stop) return;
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
            stop = true;
            return;
          }
          if (e.isTransient) {
            await _queue.recordRetry(op, e.message ?? e.code);
            report.stoppedOffline = true;
            stop = true;
            return;
          }
          await _queue.markFailed(op, code: await _failureCode(ctx, op, e), message: e.message);
          blocked.add(op.groupId);
          report.failed++;
        }
      }
    }

    Future<void> worker() async {
      while (!stop && pendingLanes.moveNext()) {
        await runLane(pendingLanes.current);
      }
    }

    await Future.wait([for (var i = 0; i < parallelism; i++) worker()]);
    return report;
  }

  /// Un 404 sur un OT dont le technicien a été retiré (flux de synchro) s'affiche « retiré de cet OT ».
  Future<String> _failureCode(ReplayContext ctx, PendingOperation op, ApiError e) async {
    final workOrderId = op.workOrderId;
    if (e.status == 404 && workOrderId != null) {
      final wo = await (ctx.db.select(ctx.db.workOrders)..where((t) => t.id.equals(workOrderId))).getSingleOrNull();
      if (wo?.removedAt != null) return removedFromWorkOrder;
    }
    return e.reason ?? e.code;
  }
}
