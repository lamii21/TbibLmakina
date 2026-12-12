import 'dart:convert';

import 'package:drift/drift.dart';

import '../../core/time.dart';
import '../local/database.dart';

/// Rang des priorités : la plus urgente d'abord.
const priorityRank = {'CRITICAL': 0, 'HIGH': 1, 'MEDIUM': 2, 'LOW': 3};

/// OT de l'écran « Mes OT du jour », en trois sections.
class MyWorkOrders {
  const MyWorkOrders({this.today = const [], this.upcoming = const [], this.done = const []});

  /// En cours, en attente de pièce, sans date ou prévus avant la fin de la journée (retards compris).
  final List<WorkOrder> today;

  /// Prévus un jour suivant.
  final List<WorkOrder> upcoming;

  /// Terminés, en attente de clôture par le responsable.
  final List<WorkOrder> done;

  bool get isEmpty => today.isEmpty && upcoming.isEmpty && done.isEmpty;
}

/// Tri : priorité, puis date prévue (sans date en dernier), puis numéro.
int compareWorkOrders(WorkOrder a, WorkOrder b) {
  final byPriority = (priorityRank[a.priority] ?? 9).compareTo(priorityRank[b.priority] ?? 9);
  if (byPriority != 0) return byPriority;
  final pa = a.plannedStart;
  final pb = b.plannedStart;
  if (pa != null && pb != null) {
    final byDate = pa.compareTo(pb);
    if (byDate != 0) return byDate;
  } else if (pa != null || pb != null) {
    return pa == null ? 1 : -1;
  }
  return a.number.compareTo(b.number);
}

/// Classe les OT par section ; la journée est celle de l'usine (Africa/Casablanca).
MyWorkOrders groupMyWorkOrders(List<WorkOrder> all, DateTime now) {
  final endOfDay = endOfFactoryDay(now);
  final today = <WorkOrder>[];
  final upcoming = <WorkOrder>[];
  final done = <WorkOrder>[];
  for (final wo in all) {
    switch (wo.status) {
      case 'DONE':
        done.add(wo);
      case 'IN_PROGRESS' || 'WAITING_PARTS':
        today.add(wo);
      default:
        final planned = wo.plannedStart;
        if (planned == null || planned.isBefore(endOfDay)) {
          today.add(wo);
        } else {
          upcoming.add(wo);
        }
    }
  }
  return MyWorkOrders(
    today: today..sort(compareWorkOrders),
    upcoming: upcoming..sort(compareWorkOrders),
    done: done..sort(compareWorkOrders),
  );
}

/// Ligne de pièce d'un OT, avec la fiche de la pièce.
class WorkOrderPart {
  const WorkOrderPart(this.line, this.part);

  final WorkOrderPartLine line;
  final Part part;
}

/// Lecture des OT dans la base locale ; les écritures passent par `ExecutionRepository`.
class WorkOrderRepository {
  WorkOrderRepository(this._db);

  final AppDatabase _db;

  Stream<List<WorkOrder>> watchAll() => _db.select(_db.workOrders).watch();

  Stream<WorkOrder?> watch(String id) =>
      (_db.select(_db.workOrders)..where((t) => t.id.equals(id))).watchSingleOrNull();

  /// Conflits de synchronisation ouverts de l'OT (décision du responsable attendue, ADR 0015).
  Stream<List<SyncConflictEntry>> watchOpenConflicts(String id) => (_db.select(_db.syncConflicts)
        ..where((t) => t.workOrderId.equals(id) & t.status.equals('OPEN')))
      .watch();

  Stream<List<WorkOrderTask>> watchTasks(String id) => (_db.select(_db.workOrderTasks)
        ..where((t) => t.workOrderId.equals(id))
        ..orderBy([(t) => OrderingTerm.asc(t.position)]))
      .watch();

  Stream<List<LockoutStep>> watchLockout(String id) => (_db.select(_db.lockoutSteps)
        ..where((t) => t.workOrderId.equals(id))
        ..orderBy([(t) => OrderingTerm.asc(t.position)]))
      .watch();

  Stream<List<LaborEntry>> watchLabor(String id) => (_db.select(_db.laborEntries)
        ..where((t) => t.workOrderId.equals(id))
        ..orderBy([(t) => OrderingTerm.asc(t.startedAt)]))
      .watch();

  Stream<List<WorkOrderPart>> watchParts(String id) {
    final query = _db.select(_db.workOrderPartLines).join([
      innerJoin(_db.parts, _db.parts.id.equalsExp(_db.workOrderPartLines.partId)),
    ])
      ..where(_db.workOrderPartLines.workOrderId.equals(id))
      ..orderBy([OrderingTerm.asc(_db.parts.reference)]);
    return query.watch().map((rows) => [
      for (final row in rows) WorkOrderPart(row.readTable(_db.workOrderPartLines), row.readTable(_db.parts)),
    ]);
  }

  /// Photos, signature, preuves : fichiers en attente (locaux) et pièces jointes du serveur.
  Stream<List<Attachment>> watchAttachments(String id) => (_db.select(_db.attachments)
        ..where((t) => t.workOrderId.equals(id))
        ..orderBy([(t) => OrderingTerm.asc(t.createdAt)]))
      .watch();

  /// Sorties et retours saisis sur le téléphone et pas encore acquittés.
  Stream<List<StockMovement>> watchPendingMovements(String id) => (_db.select(_db.stockMovements)
        ..where((t) => t.workOrderId.equals(id) & t.pending.equals(true))
        ..orderBy([(t) => OrderingTerm.asc(t.occurredAt)]))
      .watch();

  Stream<List<WorkOrder>> watchForEquipment(String equipmentId) =>
      (_db.select(_db.workOrders)..where((t) => t.equipmentId.equals(equipmentId))).watch();

  /// Transitions permises par l'API à la dernière synchro.
  static List<String> allowedTransitions(WorkOrder wo) =>
      (jsonDecode(wo.allowedTransitionsJson) as List).cast<String>();

  static List<String> assigneeNames(WorkOrder wo) => [
    for (final a in jsonDecode(wo.assigneesJson) as List)
      if (a is Map && a['name'] is String) a['name'] as String,
  ];
}
