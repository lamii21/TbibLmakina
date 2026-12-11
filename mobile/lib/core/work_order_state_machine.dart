import 'config.dart';

/// Statuts d'un OT (mêmes valeurs que l'API).
class WorkOrderStatus {
  WorkOrderStatus._();

  static const newOrder = 'NEW';
  static const planned = 'PLANNED';
  static const inProgress = 'IN_PROGRESS';
  static const waitingParts = 'WAITING_PARTS';
  static const done = 'DONE';
  static const closed = 'CLOSED';
  static const cancelled = 'CANCELLED';

  /// Avant le début des travaux : la consignation se fait ici (EI-07).
  static const beforeStart = {newOrder, planned};

  /// Gamme opératoire et sorties de pièces pendant l'intervention.
  static const working = {inProgress, waitingParts};

  /// Rapport et temps passés : une fois les travaux commencés (API : REPORTABLE).
  static const reportable = {inProgress, waitingParts, done};

  /// Sortie de pièce acceptée par l'API (ISSUE_STATUSES).
  static const partIssue = {planned, inProgress, waitingParts};

  /// Retour de pièce accepté par l'API (RETURN_STATUSES, sans CANCELLED : un OT annulé n'est pas téléchargé).
  static const partReturn = {planned, inProgress, waitingParts, done};
}

/// Condition d'une transition, avec son code dans le contrat de l'API.
enum TransitionPrecondition {
  lockoutRequired('LOCKOUT_REQUIRED'),
  reportIncomplete('REPORT_INCOMPLETE'),
  tasksIncomplete('TASKS_INCOMPLETE'),
  laborRunning('LABOR_RUNNING'),
  laborRequired('LABOR_REQUIRED'),
  restartTimeRequired('RESTART_TIME_REQUIRED');

  const TransitionPrecondition(this.code);

  final String code;
}

class ExecuteTransition {
  const ExecuteTransition(this.from, this.to, this.preconditions);

  final String from;
  final String to;
  final List<TransitionPrecondition> preconditions;
}

/// Ce que le téléphone sait d'un OT pour évaluer les conditions d'une transition. Les heures sont celles du
/// serveur (heure du téléphone corrigée de l'écart d'horloge).
class ExecutionSnapshot {
  const ExecutionSnapshot({
    required this.type,
    required this.now,
    this.lotoRequired = false,
    this.lotoCompleted = false,
    this.actionReport,
    this.causeCodeId,
    this.remedyCodeId,
    this.tasksTotal = 0,
    this.tasksDone = 0,
    this.laborRunning = false,
    this.finishedLabor = false,
    this.downtimeStart,
    this.downtimeEnd,
    this.machineRestartedAt,
  });

  final String type;
  final DateTime now;
  final bool lotoRequired;
  final bool lotoCompleted;
  final String? actionReport;
  final String? causeCodeId;
  final String? remedyCodeId;
  final int tasksTotal;
  final int tasksDone;

  /// Un chronomètre tourne sur le téléphone.
  final bool laborRunning;

  /// Au moins un temps terminé (serveur ou téléphone).
  final bool finishedLabor;
  final DateTime? downtimeStart;
  final DateTime? downtimeEnd;
  final DateTime? machineRestartedAt;

  /// Arrêt machine ouvert : la remise en marche est saisie au passage à Terminé (ADR 0009).
  bool get downtimeOpen => downtimeStart != null && downtimeEnd == null;
}

/// Copie restreinte de la machine à états des OT (ADR 0014 §6) : les seules transitions du droit EXECUTE,
/// avec leurs conditions. Le web n'en a pas besoin (il suit `allowedTransitions`) ; le téléphone, si : après
/// un changement de statut hors ligne, les transitions reçues du serveur correspondent à l'ancien statut.
///
/// `test/core/work_order_state_machine_test.dart` vérifie que cette copie est exactement la partie EXECUTE de
/// `docs/contracts/work-order-transitions.json`, que l'API maintient identique à `WorkOrderStateMachine`.
/// L'API reste l'autorité : un refus au rejeu met l'opération en échec (ADR 0014 §2).
class WorkOrderStateMachine {
  WorkOrderStateMachine._();

  /// Version du contrat de l'API sur laquelle la copie a été vérifiée.
  static const contractVersion = 1;

  static const right = 'EXECUTE';

  static const transitions = [
    ExecuteTransition(WorkOrderStatus.planned, WorkOrderStatus.inProgress, [TransitionPrecondition.lockoutRequired]),
    ExecuteTransition(WorkOrderStatus.inProgress, WorkOrderStatus.waitingParts, []),
    ExecuteTransition(WorkOrderStatus.inProgress, WorkOrderStatus.done, [
      TransitionPrecondition.reportIncomplete,
      TransitionPrecondition.tasksIncomplete,
      TransitionPrecondition.laborRunning,
      TransitionPrecondition.laborRequired,
      TransitionPrecondition.restartTimeRequired,
    ]),
    ExecuteTransition(WorkOrderStatus.waitingParts, WorkOrderStatus.inProgress, []),
  ];

  /// Rang d'avancement (« la transition la plus avancée gagne », §7.1, phase 7).
  static const ranks = {
    WorkOrderStatus.newOrder: 0,
    WorkOrderStatus.planned: 1,
    WorkOrderStatus.cancelled: 2,
    WorkOrderStatus.inProgress: 3,
    WorkOrderStatus.waitingParts: 3,
    WorkOrderStatus.done: 4,
    WorkOrderStatus.closed: 5,
  };

  static ExecuteTransition? find(String from, String to) {
    for (final t in transitions) {
      if (t.from == from && t.to == to) return t;
    }
    return null;
  }

  static bool isMoreAdvanced(String a, String b) => (ranks[a] ?? -1) > (ranks[b] ?? -1);

  /// Transitions proposées au technicien : celles du serveur tant que le statut n'a pas changé sur le
  /// téléphone, sinon la copie restreinte depuis le statut local.
  static List<String> available({
    required String status,
    required List<String> serverAllowed,
    required bool localStatusChange,
  }) {
    final executable = [for (final t in transitions) if (t.from == status) t.to];
    if (localStatusChange) return executable;
    return [for (final to in executable) if (serverAllowed.contains(to)) to];
  }

  /// Conditions non remplies pour passer de [from] à [to], dans l'ordre du contrat.
  static List<TransitionPrecondition> missing(String from, String to, ExecutionSnapshot s) {
    final transition = find(from, to);
    if (transition == null) return const [];
    return [for (final p in transition.preconditions) if (!_satisfied(p, s)) p];
  }

  static bool _satisfied(TransitionPrecondition p, ExecutionSnapshot s) => switch (p) {
    TransitionPrecondition.lockoutRequired => !s.lotoRequired || s.lotoCompleted,
    TransitionPrecondition.reportIncomplete => reportComplete(s),
    TransitionPrecondition.tasksIncomplete => s.tasksDone >= s.tasksTotal,
    TransitionPrecondition.laborRunning => !s.laborRunning,
    TransitionPrecondition.laborRequired => s.finishedLabor,
    TransitionPrecondition.restartTimeRequired => !s.downtimeOpen || restartTimeValid(s),
  };

  /// Compte rendu rempli ; un OT correctif a aussi ses codes de cause et de remède.
  static bool reportComplete(ExecutionSnapshot s) {
    if (s.actionReport == null || s.actionReport!.trim().isEmpty) return false;
    return s.type != 'CORRECTIVE' || (s.causeCodeId != null && s.remedyCodeId != null);
  }

  /// Remise en marche entre le début de l'arrêt et maintenant (tolérance de l'API : 5 minutes).
  static bool restartTimeValid(ExecutionSnapshot s) {
    final restart = s.machineRestartedAt;
    final start = s.downtimeStart;
    if (restart == null) return false;
    if (start != null && restart.isBefore(start)) return false;
    return !restart.isAfter(s.now.add(AppConfig.clockSkewTolerance));
  }
}
