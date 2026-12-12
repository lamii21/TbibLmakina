import 'dart:convert';

import 'package:drift/drift.dart';

import '../../core/ids.dart';
import '../local/database.dart';

/// Types d'opérations de la file. Chaque type a son gestionnaire dans [OperationReplayer] et doit être
/// rejouable sans doublon (ADR 0014 §2).
class OperationType {
  OperationType._();

  static const meterReadingCreate = 'METER_READING_CREATE';
  static const workOrderTransition = 'WORK_ORDER_TRANSITION';
  static const workOrderReport = 'WORK_ORDER_REPORT';
  static const laborAdd = 'LABOR_ADD';
  static const attachmentUpload = 'ATTACHMENT_UPLOAD';
  static const taskUpdate = 'TASK_UPDATE';
  static const taskPhoto = 'TASK_PHOTO';
  static const lockoutStep = 'LOCKOUT_STEP';
  static const lockoutComplete = 'LOCKOUT_COMPLETE';
  static const stockIssue = 'STOCK_ISSUE';
  static const stockReturn = 'STOCK_RETURN';
  static const workRequestCreate = 'WORK_REQUEST_CREATE';
  static const workRequestPhoto = 'WORK_REQUEST_PHOTO';
}

/// Groupes de blocage : une opération en échec bloque les suivantes de son groupe, pas les autres.
/// Les sorties et retours de pièces ont un groupe par pièce : un refus de stock ne bloque jamais l'OT.
///
/// Groupes d'envoi (phase 7, ADR 0015) : distincts des groupes de blocage. Toutes les opérations d'un même
/// OT, sorties et retours de pièces compris, partent dans l'ordre de saisie (`work-order:<id>`) ; seuls des
/// groupes d'envoi différents (OT différents, compteurs, DI) partent en parallèle.
class OperationGroup {
  OperationGroup._();

  static String workOrder(String id) => 'work-order:$id';

  static String part(String id) => 'part:$id';

  static String meter(String id) => 'meter:$id';

  static String workRequest(String id) => 'work-request:$id';
}

class OperationState {
  OperationState._();

  static const pending = 'PENDING';
  static const failed = 'FAILED';
}

/// Code local d'un envoi refusé (404) parce que le technicien a été retiré de l'OT depuis la saisie.
const removedFromWorkOrder = 'REMOVED_FROM_WORK_ORDER';

/// Groupe d'envoi effectif : [PendingOperation.sendGroup], ou le groupe de blocage (file de la phase 6).
extension SendGroup on PendingOperation {
  String get effectiveSendGroup => sendGroup ?? groupId;

  /// OT concerné par l'opération (`workOrderId` du corps), null pour un relevé ou une DI.
  String? get workOrderId {
    try {
      final payload = jsonDecode(this.payload);
      return payload is Map ? payload['workOrderId'] as String? : null;
    } on FormatException {
      return null;
    }
  }
}

/// File locale des modifications à envoyer (EF-43). Une opération n'est retirée qu'après une réponse
/// 2xx du serveur ; aucune autre voie ne la supprime (ni une erreur d'authentification, ni un redémarrage).
class PendingOperationQueue {
  PendingOperationQueue(this._db, {DateTime Function()? now}) : _now = now ?? DateTime.now;

  final AppDatabase _db;
  final DateTime Function() _now;

  /// Ajoute une opération. À appeler dans la même transaction que l'écriture locale correspondante.
  Future<String> enqueue({
    required String type,
    required String entityType,
    required String entityId,
    required String groupId,
    required Map<String, dynamic> payload,
    int? baseVersion,
    String? sendGroup,
  }) async {
    final id = newId();
    await _db.into(_db.pendingOperations).insert(PendingOperationsCompanion.insert(
      id: id,
      type: type,
      entityType: entityType,
      entityId: entityId,
      groupId: groupId,
      sendGroup: Value(sendGroup),
      baseVersion: Value(baseVersion),
      payload: jsonEncode(payload),
      createdAt: _now().toUtc(),
    ));
    return id;
  }

  /// Toutes les opérations, dans l'ordre de saisie.
  Future<List<PendingOperation>> ordered() =>
      (_db.select(_db.pendingOperations)..orderBy([(t) => OrderingTerm.asc(t.seq)])).get();

  Stream<List<PendingOperation>> watchOrdered() =>
      (_db.select(_db.pendingOperations)..orderBy([(t) => OrderingTerm.asc(t.seq)])).watch();

  Future<int> count() async {
    final c = _db.pendingOperations.seq.count();
    final row = await (_db.selectOnly(_db.pendingOperations)..addColumns([c])).getSingle();
    return row.read(c) ?? 0;
  }

  /// Vrai si l'objet a des modifications locales non envoyées : le téléchargement ne l'écrase pas.
  Future<bool> hasPendingFor(String groupId) async {
    final row = await (_db.select(_db.pendingOperations)..where((t) => t.groupId.equals(groupId))..limit(1))
        .getSingleOrNull();
    return row != null;
  }

  Future<Set<String>> pendingGroups() async {
    final rows = await _db.select(_db.pendingOperations).get();
    return rows.map((r) => r.groupId).toSet();
  }

  /// OT qui ont encore des opérations dans la file (en attente ou en échec) : le téléchargement ne les
  /// supprime pas, même retirés ou clôturés (aucune saisie perdue).
  Future<Set<String>> workOrdersWithOperations() async {
    final rows = await _db.select(_db.pendingOperations).get();
    return {for (final r in rows) ?r.workOrderId};
  }

  /// Opérations refusées (404) d'un OT dont le technicien a été retiré : affichées « retiré de cet OT ».
  Future<void> markRemovedFromWorkOrder(String workOrderId) async {
    for (final op in await ordered()) {
      if (op.state == OperationState.failed && op.workOrderId == workOrderId &&
          (op.lastErrorCode == 'RESOURCE_NOT_FOUND' || op.lastErrorCode == 'HTTP_404')) {
        await (_db.update(_db.pendingOperations)..where((t) => t.seq.equals(op.seq)))
            .write(const PendingOperationsCompanion(lastErrorCode: Value(removedFromWorkOrder)));
      }
    }
  }

  /// Envoyée et acceptée par le serveur.
  Future<void> complete(int seq) => (_db.delete(_db.pendingOperations)..where((t) => t.seq.equals(seq))).go();

  /// Erreur passagère (réseau, 5xx) : on réessaiera telle quelle.
  Future<void> recordRetry(PendingOperation op, String error) =>
      (_db.update(_db.pendingOperations)..where((t) => t.seq.equals(op.seq))).write(PendingOperationsCompanion(
        attempts: Value(op.attempts + 1),
        lastError: Value(error),
      ));

  /// Refus du serveur (404, 409, 422) : l'opération est gardée, en échec, jusqu'à une action du technicien.
  Future<void> markFailed(PendingOperation op, {required String code, String? message}) =>
      (_db.update(_db.pendingOperations)..where((t) => t.seq.equals(op.seq))).write(PendingOperationsCompanion(
        attempts: Value(op.attempts + 1),
        state: const Value(OperationState.failed),
        lastErrorCode: Value(code),
        lastError: Value(message),
      ));

  /// « Réessayer » dans l'écran Synchronisation.
  Future<void> retry(int seq) =>
      (_db.update(_db.pendingOperations)..where((t) => t.seq.equals(seq)))
          .write(const PendingOperationsCompanion(state: Value(OperationState.pending)));

  Future<void> retryAll() =>
      (_db.update(_db.pendingOperations)..where((t) => t.state.equals(OperationState.failed)))
          .write(const PendingOperationsCompanion(state: Value(OperationState.pending)));
}
