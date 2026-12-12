import 'dart:io';

import 'package:drift/drift.dart';

import '../../core/clock_skew.dart';
import '../../core/config.dart';
import '../../core/ids.dart';
import '../../core/work_order_state_machine.dart';
import '../local/database.dart';
import '../queue/pending_operation_queue.dart';
import 'work_order_repository.dart';

/// Transition refusée sur le téléphone : conditions non remplies (liste de ce qui manque).
class TransitionBlocked implements Exception {
  const TransitionBlocked(this.missing);

  final List<TransitionPrecondition> missing;
}

/// Saisie impossible dans l'état actuel de l'OT (statut, consignation déjà validée…).
class ActionNotAllowed implements Exception {
  const ActionNotAllowed(this.reason);

  final String reason;
}

/// Consignation incomplète : étapes non cochées ou photo de preuve absente (API : `LOCKOUT_INCOMPLETE`).
class LockoutIncomplete implements Exception {
  const LockoutIncomplete({required this.uncheckedSteps, required this.proofPhoto});

  final int uncheckedSteps;
  final bool proofPhoto;
}

/// Retour supérieur aux sorties nettes de l'OT (API : `RETURN_EXCEEDS_ISSUED`).
class ReturnExceedsIssued implements Exception {
  const ReturnExceedsIssued(this.issued);

  final double issued;
}

/// Heures de début et de fin d'un temps passé incohérentes.
class InvalidLaborTime implements Exception {
  const InvalidLaborTime();
}

/// Types de pièces jointes de l'API.
class AttachmentKind {
  AttachmentKind._();

  static const photoBefore = 'PHOTO_BEFORE';
  static const photoAfter = 'PHOTO_AFTER';
  static const signature = 'SIGNATURE';
  static const lotoProof = 'LOTO_PROOF';
  static const taskPhoto = 'TASK_PHOTO';
  static const workRequestPhoto = 'PHOTO';

  static const workOrderKinds = {photoBefore, photoAfter, signature, lotoProof};
}

/// Fichiers en attente d'envoi (photos, signature) : répertoire privé de l'application, hors de la base
/// chiffrée (ADR 0014 §8). Supprimés après la réponse 2xx du serveur.
class AttachmentFiles {
  AttachmentFiles(this._directory);

  final Future<Directory> Function() _directory;

  /// Range la photo prise par la caméra (déjà réduite en JPEG de 1600 px au plus).
  Future<File> importPhoto(String sourcePath, String id) async {
    // Entrées-sorties synchrones : une photo réduite pèse quelques centaines de Ko.
    final target = File('${(await _directory()).path}/$id.jpg');
    final source = File(sourcePath);
    source.copySync(target.path);
    try {
      source.deleteSync();
    } on FileSystemException {
      // Le fichier temporaire de la caméra sera nettoyé par le système.
    }
    return target;
  }

  Future<File> writeBytes(Uint8List bytes, String id, String extension) async {
    final target = File('${(await _directory()).path}/$id.$extension');
    target.writeAsBytesSync(bytes, flush: true);
    return target;
  }
}

/// Une photo à joindre à une DI : chemin du fichier pris par la caméra.
typedef PhotoPath = String;

/// Exécution des OT sur le téléphone (EF-41, EF-42, EI-07). Chaque saisie écrit la donnée locale **et**
/// l'opération à envoyer dans la même transaction (ADR 0014 §1) ; les horodatages sont ceux du téléphone,
/// corrigés de l'écart d'horloge à l'envoi.
class ExecutionRepository {
  ExecutionRepository(this._db, this._queue, this._files, this._skew, {DateTime Function()? now})
    : _now = now ?? DateTime.now;

  final AppDatabase _db;
  final PendingOperationQueue _queue;
  final AttachmentFiles _files;
  final ClockSkew _skew;
  final DateTime Function() _now;

  DateTime _phoneNow() => _now().toUtc();

  Future<WorkOrder> _workOrder(String id) =>
      (_db.select(_db.workOrders)..where((t) => t.id.equals(id))).getSingle();

  Future<void> _enqueue(String type, String workOrderId, Map<String, dynamic> payload,
      {String entityType = 'WorkOrder', String? entityId, int? baseVersion}) =>
    _queue.enqueue(
      type: type,
      entityType: entityType,
      entityId: entityId ?? workOrderId,
      groupId: OperationGroup.workOrder(workOrderId),
      payload: {'workOrderId': workOrderId, ...payload},
      baseVersion: baseVersion,
    );

  void _requireStatus(WorkOrder wo, Set<String> allowed) {
    if (!allowed.contains(wo.status)) throw ActionNotAllowed('STATUS_${wo.status}');
  }

  // ---- Transitions (ADR 0014 §6) ----

  /// Vrai si le statut a changé sur le téléphone et n'est pas encore envoyé : la copie restreinte s'applique.
  Future<bool> hasLocalStatusChange(String workOrderId) async {
    final row = await (_db.select(_db.pendingOperations)
          ..where((t) => t.groupId.equals(OperationGroup.workOrder(workOrderId)) &
              t.type.equals(OperationType.workOrderTransition))
          ..limit(1))
        .getSingleOrNull();
    return row != null;
  }

  /// État de l'OT vu du téléphone, pour évaluer les conditions des transitions.
  Future<ExecutionSnapshot> snapshot(String workOrderId) async {
    final wo = await _workOrder(workOrderId);
    final tasks = await (_db.select(_db.workOrderTasks)..where((t) => t.workOrderId.equals(workOrderId))).get();
    final labor = await (_db.select(_db.laborEntries)..where((t) => t.workOrderId.equals(workOrderId))).get();
    return executionSnapshot(wo, tasks, labor, skew: _skew, now: _phoneNow());
  }

  Future<void> transition(String workOrderId, String to) => _db.transaction(() async {
    final wo = await _workOrder(workOrderId);
    final available = WorkOrderStateMachine.available(
      status: wo.status,
      serverAllowed: WorkOrderRepository.allowedTransitions(wo),
      localStatusChange: await hasLocalStatusChange(workOrderId),
    );
    if (!available.contains(to)) throw ActionNotAllowed('TRANSITION_${wo.status}_$to');
    final s = await snapshot(workOrderId);
    final missing = WorkOrderStateMachine.missing(wo.status, to, s);
    if (missing.isNotEmpty) throw TransitionBlocked(missing);
    final restart = to == WorkOrderStatus.done && s.downtimeOpen ? wo.machineRestartedAt : null;
    await (_db.update(_db.workOrders)..where((t) => t.id.equals(workOrderId))).write(WorkOrdersCompanion(
      status: Value(to),
      downtimeEnd: restart == null ? const Value.absent() : Value(_skew.correct(restart)),
    ));
    // Version lue avant la saisie, gelée dans la file (ADR 0015) ; heure réelle de la transition.
    await _enqueue(OperationType.workOrderTransition, workOrderId, {
      'to': to,
      'occurredAt': _phoneNow().toIso8601String(),
      if (restart != null) 'machineRestartedAt': restart.toIso8601String(),
    }, baseVersion: wo.serverVersion);
  });

  // ---- Rapport et remise en marche (EF-15, EF-16) ----

  /// Enregistre le rapport. Une seule opération si quelque chose a changé ; corps complet (`PUT`).
  Future<bool> saveReport(String workOrderId, {String? symptomCodeId, String? causeCodeId, String? remedyCodeId,
      String? actionReport}) => _db.transaction(() async {
    final wo = await _workOrder(workOrderId);
    _requireStatus(wo, WorkOrderStatus.reportable);
    final text = actionReport?.trim().isEmpty ?? true ? null : actionReport!.trim();
    if (wo.symptomCodeId == symptomCodeId && wo.causeCodeId == causeCodeId && wo.remedyCodeId == remedyCodeId &&
        wo.actionReport == text) {
      return false;
    }
    await (_db.update(_db.workOrders)..where((t) => t.id.equals(workOrderId))).write(WorkOrdersCompanion(
      symptomCodeId: Value(symptomCodeId),
      causeCodeId: Value(causeCodeId),
      remedyCodeId: Value(remedyCodeId),
      actionReport: Value(text),
    ));
    // `base` : valeurs lues AVANT cette saisie (ligne locale), gelées dans la file. Après une saisie
    // précédente non encore envoyée, c'est sa valeur : la file part dans l'ordre, le serveur l'aura reçue.
    await _enqueue(OperationType.workOrderReport, workOrderId, {
      'symptomCodeId': symptomCodeId,
      'causeCodeId': causeCodeId,
      'remedyCodeId': remedyCodeId,
      'actionReport': text,
      'base': {
        'symptomCodeId': wo.symptomCodeId,
        'causeCodeId': wo.causeCodeId,
        'remedyCodeId': wo.remedyCodeId,
        'actionReport': wo.actionReport,
      },
    }, baseVersion: wo.serverVersion);
    return true;
  });

  /// Heure de remise en marche (heure du téléphone), envoyée avec le passage à Terminé (ADR 0009).
  Future<void> setMachineRestartedAt(String workOrderId, DateTime? restartedAt) async {
    final wo = await _workOrder(workOrderId);
    if (wo.status == WorkOrderStatus.done || wo.status == WorkOrderStatus.closed) {
      throw ActionNotAllowed('STATUS_${wo.status}');
    }
    await (_db.update(_db.workOrders)..where((t) => t.id.equals(workOrderId)))
        .write(WorkOrdersCompanion(machineRestartedAt: Value(restartedAt?.toUtc())));
  }

  // ---- Temps passés : chronomètre sur le téléphone (ADR 0014 §2) ----

  Future<LaborEntry> startTimer(String workOrderId, LocalUser me) => _db.transaction(() async {
    final wo = await _workOrder(workOrderId);
    _requireStatus(wo, {WorkOrderStatus.inProgress});
    final running = await (_db.select(_db.laborEntries)
          ..where((t) => t.workOrderId.equals(workOrderId) & t.finishedAt.isNull()))
        .get();
    if (running.isNotEmpty) return running.first;
    final entry = LaborEntry(
      id: newId(),
      workOrderId: workOrderId,
      technicianId: me.id,
      technicianName: '${me.firstName} ${me.lastName}'.trim(),
      startedAt: _phoneNow(),
      pending: true,
    );
    await _db.into(_db.laborEntries).insert(entry);
    return entry;
  });

  /// Arrête le chronomètre : le temps part dans la file avec son `id` (rejouable).
  Future<void> stopTimer(String entryId) => _db.transaction(() async {
    final entry = await (_db.select(_db.laborEntries)..where((t) => t.id.equals(entryId))).getSingle();
    if (entry.finishedAt != null) return;
    var finished = _phoneNow();
    if (!finished.isAfter(entry.startedAt)) finished = entry.startedAt.add(const Duration(seconds: 1));
    await _finishLabor(entry, finished);
  });

  /// Temps saisi après coup (oubli du chronomètre).
  Future<void> addLabor(String workOrderId, LocalUser me, DateTime startedAt, DateTime finishedAt) =>
      _db.transaction(() async {
    final wo = await _workOrder(workOrderId);
    _requireStatus(wo, WorkOrderStatus.reportable);
    final start = startedAt.toUtc();
    final end = finishedAt.toUtc();
    if (!end.isAfter(start) || end.isAfter(_phoneNow().add(AppConfig.clockSkewTolerance))) {
      throw const InvalidLaborTime();
    }
    final entry = LaborEntry(
      id: newId(),
      workOrderId: workOrderId,
      technicianId: me.id,
      technicianName: '${me.firstName} ${me.lastName}'.trim(),
      startedAt: start,
      pending: true,
    );
    await _db.into(_db.laborEntries).insert(entry);
    await _finishLabor(entry, end);
  });

  Future<void> _finishLabor(LaborEntry entry, DateTime finished) async {
    await (_db.update(_db.laborEntries)..where((t) => t.id.equals(entry.id)))
        .write(LaborEntriesCompanion(finishedAt: Value(finished), pending: const Value(true)));
    await _enqueue(OperationType.laborAdd, entry.workOrderId, {
      'id': entry.id,
      'technicianId': entry.technicianId,
      'startedAt': entry.startedAt.toIso8601String(),
      'finishedAt': finished.toIso8601String(),
      'notes': entry.notes,
      // Heure de la saisie : un technicien retiré de l'OT depuis voit encore accepter ce temps (ADR 0015).
      'occurredAt': _phoneNow().toIso8601String(),
    }, entityType: 'Labor', entityId: entry.id);
  }

  // ---- Consignation (EI-07) ----

  Future<void> setLockoutStep(String workOrderId, String stepId, bool checked) => _db.transaction(() async {
    final wo = await _workOrder(workOrderId);
    _requireStatus(wo, WorkOrderStatus.beforeStart);
    if (!wo.lotoRequired || wo.lotoCompleted) throw const ActionNotAllowed('LOCKOUT_COMPLETED');
    await (_db.update(_db.lockoutSteps)..where((t) => t.id.equals(stepId))).write(LockoutStepsCompanion(
      checked: Value(checked),
      checkedAt: Value(checked ? _phoneNow() : null),
    ));
    await _enqueue(OperationType.lockoutStep, workOrderId, {'stepId': stepId, 'checked': checked},
        entityType: 'LockoutStep', entityId: stepId);
  });

  /// Valide la consignation : toutes les étapes cochées et une photo de preuve (envoyée avant, même groupe).
  Future<void> completeLockout(String workOrderId) => _db.transaction(() async {
    final wo = await _workOrder(workOrderId);
    _requireStatus(wo, WorkOrderStatus.beforeStart);
    if (!wo.lotoRequired || wo.lotoCompleted) return;
    final steps = await (_db.select(_db.lockoutSteps)..where((t) => t.workOrderId.equals(workOrderId))).get();
    final unchecked = steps.where((s) => !s.checked).length;
    final proof = await (_db.select(_db.attachments)
          ..where((t) => t.workOrderId.equals(workOrderId) & t.kind.equals(AttachmentKind.lotoProof))
          ..limit(1))
        .getSingleOrNull();
    if (unchecked > 0 || proof == null) {
      throw LockoutIncomplete(uncheckedSteps: unchecked, proofPhoto: proof != null);
    }
    await (_db.update(_db.workOrders)..where((t) => t.id.equals(workOrderId)))
        .write(const WorkOrdersCompanion(lotoCompleted: Value(true)));
    await _enqueue(OperationType.lockoutComplete, workOrderId, {});
  });

  // ---- Photos et signature (ADR 0014 §8) ----

  /// Photo avant / après ou preuve de consignation, prise par la caméra.
  Future<Attachment> addWorkOrderPhoto(String workOrderId, String kind, PhotoPath photo) async {
    if (!AttachmentKind.workOrderKinds.contains(kind)) throw ArgumentError.value(kind, 'kind');
    final wo = await _workOrder(workOrderId);
    if (wo.status == WorkOrderStatus.closed || wo.status == WorkOrderStatus.cancelled) {
      throw ActionNotAllowed('STATUS_${wo.status}');
    }
    final id = newId();
    final file = await _files.importPhoto(photo, id);
    return _addWorkOrderFile(workOrderId, kind, id, file, 'image/jpeg');
  }

  /// Signature au doigt (PNG).
  Future<Attachment> addSignature(String workOrderId, Uint8List png) async {
    final id = newId();
    final file = await _files.writeBytes(png, id, 'png');
    return _addWorkOrderFile(workOrderId, AttachmentKind.signature, id, file, 'image/png');
  }

  Future<Attachment> _addWorkOrderFile(String workOrderId, String kind, String id, File file, String contentType) =>
      _db.transaction(() async {
    final attachment = Attachment(
      id: id,
      workOrderId: workOrderId,
      kind: kind,
      fileName: file.uri.pathSegments.last,
      localPath: file.path,
      sizeBytes: file.lengthSync(),
      uploaded: false,
      createdAt: _phoneNow(),
    );
    await _db.into(_db.attachments).insert(attachment);
    await _enqueue(OperationType.attachmentUpload, workOrderId, {
      'id': id,
      'kind': kind,
      'path': file.path,
      'fileName': attachment.fileName,
      'contentType': contentType,
      'occurredAt': attachment.createdAt.toIso8601String(),
    }, entityType: 'Attachment', entityId: id);
    return attachment;
  });

  // ---- Gamme opératoire (EF-23) ----

  Future<WorkOrderTask> _editableTask(String taskId, String type) async {
    final task = await (_db.select(_db.workOrderTasks)..where((t) => t.id.equals(taskId))).getSingle();
    if (task.type != type) throw ActionNotAllowed('TASK_TYPE_${task.type}');
    _requireStatus(await _workOrder(task.workOrderId), WorkOrderStatus.working);
    return task;
  }

  Future<void> checkTask(String taskId, bool checked) => _db.transaction(() async {
    final task = await _editableTask(taskId, 'CHECK');
    await _updateTask(task, WorkOrderTasksCompanion(done: Value(checked)),
        {'checked': checked, 'measuredValue': null, 'comment': task.comment});
  });

  /// Valeur mesurée (null efface la mesure) ; hors des seuils, l'étape est marquée « hors tolérance ».
  Future<void> measureTask(String taskId, double? value, {String? comment}) => _db.transaction(() async {
    final task = await _editableTask(taskId, 'MEASURE');
    final note = comment?.trim().isEmpty ?? true ? null : comment!.trim();
    await _updateTask(task, WorkOrderTasksCompanion(
      measuredValue: Value(value),
      done: Value(value != null),
      outOfRange: Value(value != null && outOfRange(value, task.minValue, task.maxValue)),
      comment: Value(note),
    ), {'checked': null, 'measuredValue': value, 'comment': note});
  });

  static bool outOfRange(double value, double? min, double? max) =>
      (min != null && value < min) || (max != null && value > max);

  Future<void> _updateTask(WorkOrderTask task, WorkOrderTasksCompanion changes, Map<String, dynamic> body) async {
    await (_db.update(_db.workOrderTasks)..where((t) => t.id.equals(task.id))).write(changes);
    await _refreshTaskProgress(task.workOrderId);
    // `base` : état de l'étape lu avant la saisie (fusion champ par champ, ADR 0015).
    await _enqueue(OperationType.taskUpdate, task.workOrderId, {
      'taskId': task.id,
      ...body,
      'base': {
        'checked': task.type == 'CHECK' ? task.done : null,
        'measuredValue': task.measuredValue,
        'comment': task.comment,
      },
    }, entityType: 'WorkOrderTask', entityId: task.id, baseVersion: task.serverVersion);
  }

  /// Photo d'une étape PHOTO : l'étape est faite dès la photo prise.
  Future<void> addTaskPhoto(String taskId, PhotoPath photo) async {
    final task = await _editableTask(taskId, 'PHOTO');
    final id = newId();
    final file = await _files.importPhoto(photo, id);
    await _db.transaction(() async {
      await _db.into(_db.attachments).insert(Attachment(
        id: id,
        workOrderId: task.workOrderId,
        taskId: task.id,
        kind: AttachmentKind.taskPhoto,
        fileName: file.uri.pathSegments.last,
        localPath: file.path,
        sizeBytes: file.lengthSync(),
        uploaded: false,
        createdAt: _phoneNow(),
      ));
      await (_db.update(_db.workOrderTasks)..where((t) => t.id.equals(task.id)))
          .write(WorkOrderTasksCompanion(done: const Value(true), photoAttachmentId: Value(id)));
      await _refreshTaskProgress(task.workOrderId);
      await _enqueue(OperationType.taskPhoto, task.workOrderId, {
        'id': id,
        'taskId': task.id,
        'path': file.path,
        'fileName': file.uri.pathSegments.last,
        'contentType': 'image/jpeg',
      }, entityType: 'WorkOrderTask', entityId: task.id, baseVersion: task.serverVersion);
    });
  }

  Future<void> _refreshTaskProgress(String workOrderId) async {
    final tasks = await (_db.select(_db.workOrderTasks)..where((t) => t.workOrderId.equals(workOrderId))).get();
    await (_db.update(_db.workOrders)..where((t) => t.id.equals(workOrderId))).write(WorkOrdersCompanion(
      tasksTotal: Value(tasks.length),
      tasksDone: Value(tasks.where((t) => t.done).length),
    ));
  }

  // ---- Pièces : des mouvements, jamais une quantité de stock (§7.1, correction B) ----

  Future<void> issuePart(String workOrderId, String partId, double quantity) =>
      _movement(workOrderId, partId, quantity, issue: true);

  Future<void> returnPart(String workOrderId, String partId, double quantity) =>
      _movement(workOrderId, partId, quantity, issue: false);

  Future<void> _movement(String workOrderId, String partId, double quantity, {required bool issue}) =>
      _db.transaction(() async {
    if (quantity <= 0) throw ArgumentError.value(quantity, 'quantity');
    final wo = await _workOrder(workOrderId);
    _requireStatus(wo, issue ? WorkOrderStatus.partIssue : WorkOrderStatus.partReturn);
    final line = await (_db.select(_db.workOrderPartLines)
          ..where((t) => t.workOrderId.equals(workOrderId) & t.partId.equals(partId)))
        .getSingleOrNull();
    final issued = line?.quantityIssued ?? 0;
    if (!issue && quantity > issued) throw ReturnExceedsIssued(issued);
    final id = newId();
    final occurredAt = _phoneNow();
    await _db.into(_db.stockMovements).insert(StockMovement(
      id: id,
      workOrderId: workOrderId,
      partId: partId,
      type: issue ? 'ISSUE' : 'RETURN',
      quantity: quantity,
      occurredAt: occurredAt,
      pending: true,
    ));
    // Affichage seulement : la synchro suivante remplace la ligne par les sorties nettes du serveur.
    await _db.into(_db.workOrderPartLines).insertOnConflictUpdate(WorkOrderPartLinesCompanion.insert(
      workOrderId: workOrderId,
      partId: partId,
      quantityReserved: Value(line?.quantityReserved ?? 0),
      quantityIssued: Value(issue ? issued + quantity : issued - quantity),
    ));
    await _queue.enqueue(
      type: issue ? OperationType.stockIssue : OperationType.stockReturn,
      entityType: 'StockMovement',
      entityId: id,
      groupId: OperationGroup.part(partId),
      // Envoyée dans l'ordre avec les autres saisies de l'OT (avant Terminé), bloquée seulement avec sa pièce.
      sendGroup: OperationGroup.workOrder(workOrderId),
      payload: {
        'id': id,
        'workOrderId': workOrderId,
        'partId': partId,
        'quantity': quantity,
        'occurredAt': occurredAt.toIso8601String(),
      },
    );
  });

  // ---- Demande d'intervention rapide (EF-10) ----

  Future<WorkRequest> createWorkRequest({
    required String equipmentId,
    required String description,
    required String urgency,
    required bool equipmentStopped,
    String? symptomCodeId,
    List<PhotoPath> photos = const [],
  }) async {
    final id = newId();
    final files = <(String, File)>[];
    for (final photo in photos.take(5)) {
      final photoId = newId();
      files.add((photoId, await _files.importPhoto(photo, photoId)));
    }
    return _db.transaction(() async {
      final request = WorkRequest(
        id: id,
        equipmentId: equipmentId,
        description: description.trim(),
        urgency: urgency,
        equipmentStopped: equipmentStopped,
        observedAt: _phoneNow(),
        pending: true,
      );
      await _db.into(_db.workRequests).insert(request);
      final group = OperationGroup.workRequest(id);
      await _queue.enqueue(
        type: OperationType.workRequestCreate,
        entityType: 'WorkRequest',
        entityId: id,
        groupId: group,
        payload: {
          'id': id,
          'equipmentId': equipmentId,
          'description': request.description,
          'urgency': urgency,
          'equipmentStopped': equipmentStopped,
          'observedAt': request.observedAt.toIso8601String(),
          'symptomCodeId': symptomCodeId,
        },
      );
      for (final (photoId, file) in files) {
        await _db.into(_db.attachments).insert(Attachment(
          id: photoId,
          workRequestId: id,
          kind: AttachmentKind.workRequestPhoto,
          fileName: file.uri.pathSegments.last,
          localPath: file.path,
          sizeBytes: file.lengthSync(),
          uploaded: false,
          createdAt: request.observedAt,
        ));
        await _queue.enqueue(
          type: OperationType.workRequestPhoto,
          entityType: 'Attachment',
          entityId: photoId,
          groupId: group,
          payload: {
            'id': photoId,
            'workRequestId': id,
            'path': file.path,
            'fileName': file.uri.pathSegments.last,
            'contentType': 'image/jpeg',
          },
        );
      }
      if (equipmentStopped) {
        // Comme le serveur à la réception : la machine passe « en panne » dans son dossier.
        await (_db.update(_db.equipmentItems)..where((t) => t.id.equals(equipmentId)))
            .write(const EquipmentItemsCompanion(status: Value('DOWN')));
      }
      return request;
    });
  }
}

/// Instantané des conditions de transition : rapport, gamme, temps et remise en marche, en heure serveur.
ExecutionSnapshot executionSnapshot(WorkOrder wo, List<WorkOrderTask> tasks, List<LaborEntry> labor,
    {required ClockSkew skew, required DateTime now}) {
  final restart = wo.machineRestartedAt;
  return ExecutionSnapshot(
    type: wo.type,
    now: skew.correct(now),
    lotoRequired: wo.lotoRequired,
    lotoCompleted: wo.lotoCompleted,
    actionReport: wo.actionReport,
    causeCodeId: wo.causeCodeId,
    remedyCodeId: wo.remedyCodeId,
    tasksTotal: tasks.isEmpty ? wo.tasksTotal : tasks.length,
    tasksDone: tasks.isEmpty ? wo.tasksDone : tasks.where((t) => t.done).length,
    laborRunning: labor.any((l) => l.finishedAt == null),
    finishedLabor: labor.any((l) => l.finishedAt != null),
    downtimeStart: wo.downtimeStart,
    downtimeEnd: wo.downtimeEnd,
    machineRestartedAt: restart == null ? null : skew.correct(restart),
  );
}
