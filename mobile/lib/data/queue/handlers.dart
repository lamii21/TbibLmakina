import 'dart:io';

import 'package:dio/dio.dart';
import 'package:drift/drift.dart';

import '../local/database.dart';
import '../remote/api_error.dart';
import '../sync/json.dart';
import 'operation_replayer.dart';
import 'pending_operation_queue.dart';

/// Gestionnaires des opérations de la file, un par type (ADR 0014 §2). Chacun est rejouable sans doublon :
/// `id` client pour les créations et les fichiers, corps complet pour les `PUT`, et un refus « déjà fait »
/// reconnu comme un succès quand la première réponse s'est perdue.
Map<String, OperationHandler> operationHandlers() => {
  OperationType.meterReadingCreate: meterReadingHandler,
  OperationType.workOrderTransition: transitionHandler,
  OperationType.workOrderReport: reportHandler,
  OperationType.laborAdd: laborHandler,
  OperationType.attachmentUpload: attachmentHandler,
  OperationType.taskUpdate: taskUpdateHandler,
  OperationType.taskPhoto: taskPhotoHandler,
  OperationType.lockoutStep: lockoutStepHandler,
  OperationType.lockoutComplete: lockoutCompleteHandler,
  OperationType.stockIssue: stockMovementHandler('issues'),
  OperationType.stockReturn: stockMovementHandler('returns'),
  OperationType.workRequestCreate: workRequestHandler,
  OperationType.workRequestPhoto: workRequestPhotoHandler,
};

const _concurrentModification = 'CONCURRENT_MODIFICATION';

/// Fichier d'une photo en attente disparu du téléphone (stockage vidé) : l'opération passe en échec.
const localFileMissing = 'LOCAL_FILE_MISSING';

/// `POST /api/meters/{id}/readings` avec l'`id` du relevé : rejouable sans doublon (ADR 0005).
Future<void> meterReadingHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  await ctx.api.post<Map<String, dynamic>>('/meters/${p['meterId']}/readings', data: {
    'id': p['id'],
    'value': p['value'],
    'readAt': ctx.phoneTime(p['readAt']),
  });
  await (ctx.db.update(ctx.db.meterReadings)..where((t) => t.id.equals(p['id'] as String)))
      .write(const MeterReadingsCompanion(pending: Value(false)));
}

// ---- Versions (verrouillage optimiste) ----

/// Version de l'OT à envoyer : la dernière acquittée par le serveur, écrite dans la base locale par chaque
/// opération acceptée. Une opération refusée pour modification concurrente puis relancée par le technicien
/// (« Réessayer ») repart de la version actuelle du serveur : il a choisi d'écraser (phase 6 ; fusion en
/// phase 7).
Future<int?> workOrderVersion(PendingOperation op, ReplayContext ctx, String id) async {
  if (op.lastErrorCode == _concurrentModification) {
    return _summaryVersion(await ctx.api.get<Map<String, dynamic>>('/work-orders/$id'));
  }
  final wo = await (ctx.db.select(ctx.db.workOrders)..where((t) => t.id.equals(id))).getSingleOrNull();
  return wo?.serverVersion ?? op.baseVersion;
}

int? _summaryVersion(Map<String, dynamic>? detail) => (asMap(detail?['summary'])['version'] as num?)?.toInt();

Future<void> storeWorkOrderVersion(ReplayContext ctx, String id, Map<String, dynamic>? detail) async {
  final version = _summaryVersion(detail);
  if (version == null) return;
  await (ctx.db.update(ctx.db.workOrders)..where((t) => t.id.equals(id)))
      .write(WorkOrdersCompanion(serverVersion: Value(version)));
}

Future<Map<String, dynamic>> _workOrderDetail(ReplayContext ctx, String id) =>
    ctx.api.get<Map<String, dynamic>>('/work-orders/$id');

// ---- OT : statut, rapport, temps ----

/// `POST /work-orders/{id}/transitions`. Un 409 `INVALID_TRANSITION` dont le statut serveur (`from`) est
/// déjà la cible veut dire que le premier envoi est passé : succès.
Future<void> transitionHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  final id = p['workOrderId'] as String;
  final to = p['to'] as String;
  try {
    final response = await ctx.api.post<Map<String, dynamic>>('/work-orders/$id/transitions', data: {
      'to': to,
      'version': await workOrderVersion(op, ctx, id),
      'machineRestartedAt': ctx.phoneTime(p['machineRestartedAt']),
    });
    await storeWorkOrderVersion(ctx, id, response.data);
  } on ApiError catch (e) {
    if (e.code != 'INVALID_TRANSITION' || e.details['from'] != to) rethrow;
    await storeWorkOrderVersion(ctx, id, await _workOrderDetail(ctx, id));
  }
}

/// `PUT /work-orders/{id}/report` (corps complet). Un 409 `CONCURRENT_MODIFICATION` alors que le serveur a
/// exactement ce rapport veut dire que le premier envoi est passé (réponse perdue) : succès.
Future<void> reportHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  final id = p['workOrderId'] as String;
  final report = {
    'symptomCodeId': p['symptomCodeId'],
    'causeCodeId': p['causeCodeId'],
    'remedyCodeId': p['remedyCodeId'],
    'actionReport': p['actionReport'],
  };
  try {
    final response = await ctx.api.put<Map<String, dynamic>>('/work-orders/$id/report',
        data: {...report, 'version': await workOrderVersion(op, ctx, id)});
    await storeWorkOrderVersion(ctx, id, response.data);
  } on ApiError catch (e) {
    if (e.code != _concurrentModification) rethrow;
    final detail = await _workOrderDetail(ctx, id);
    if (!sameReport(detail, report)) rethrow;
    await storeWorkOrderVersion(ctx, id, detail);
  }
}

bool sameReport(Map<String, dynamic> detail, Map<String, dynamic> report) =>
    idOf(detail['symptomCode']) == report['symptomCodeId'] &&
    idOf(detail['causeCode']) == report['causeCodeId'] &&
    idOf(detail['remedyCode']) == report['remedyCodeId'] &&
    _text(detail['actionReport']) == _text(report['actionReport']);

String? _text(Object? value) {
  final s = value is String ? value.trim() : null;
  return s == null || s.isEmpty ? null : s;
}

/// `POST /work-orders/{id}/labor` avec l'`id` du temps : le chronomètre tourne sur le téléphone, les deux
/// heures sont corrigées de l'écart d'horloge à l'envoi.
Future<void> laborHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  final id = p['workOrderId'] as String;
  final response = await ctx.api.post<Map<String, dynamic>>('/work-orders/$id/labor', data: {
    'id': p['id'],
    'technicianId': p['technicianId'],
    'startedAt': ctx.phoneTime(p['startedAt']),
    'finishedAt': ctx.phoneTime(p['finishedAt']),
    'notes': p['notes'],
  });
  await storeWorkOrderVersion(ctx, id, response.data);
  await (ctx.db.update(ctx.db.laborEntries)..where((t) => t.id.equals(p['id'] as String)))
      .write(const LaborEntriesCompanion(pending: Value(false)));
}

// ---- Fichiers (ADR 0014 §8) ----

/// Formulaire d'envoi d'un fichier en attente ; le fichier local n'est supprimé qu'après la réponse 2xx.
FormData Function() fileForm(Map<String, dynamic> p) {
  final path = p['path'] as String;
  if (!File(path).existsSync()) throw ApiError(code: localFileMissing, message: path);
  final contentType = DioMediaType.parse((p['contentType'] as String?) ?? 'image/jpeg');
  return () => FormData.fromMap({
    'file': MultipartFile.fromFileSync(path, filename: p['fileName'] as String?, contentType: contentType),
  });
}

Future<void> markUploaded(ReplayContext ctx, String attachmentId, String? path) async {
  await (ctx.db.update(ctx.db.attachments)..where((t) => t.id.equals(attachmentId)))
      .write(const AttachmentsCompanion(uploaded: Value(true), localPath: Value(null)));
  if (path == null) return;
  try {
    final file = File(path);
    if (file.existsSync()) file.deleteSync();
  } on FileSystemException {
    // Fichier verrouillé : il sera ignoré ; la pièce jointe est bien sur le serveur.
  }
}

/// Photo avant / après, signature ou preuve de consignation : `id` client, un renvoi répond 200.
Future<void> attachmentHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  await ctx.api.upload<Map<String, dynamic>>('/work-orders/${p['workOrderId']}/attachments', fileForm(p),
      query: {'kind': p['kind'], 'id': p['id']});
  await markUploaded(ctx, p['id'] as String, p['path'] as String?);
}

// ---- Gamme opératoire ----

Future<int?> _taskVersion(PendingOperation op, ReplayContext ctx, String workOrderId, String taskId) async {
  if (op.lastErrorCode == _concurrentModification) {
    return (asMap(await _fetchTask(ctx, workOrderId, taskId))['version'] as num?)?.toInt();
  }
  final task = await (ctx.db.select(ctx.db.workOrderTasks)..where((t) => t.id.equals(taskId))).getSingleOrNull();
  return task?.serverVersion ?? op.baseVersion;
}

Future<Map<String, dynamic>?> _fetchTask(ReplayContext ctx, String workOrderId, String taskId) async {
  final tasks = asList(await ctx.api.get<List<dynamic>>('/work-orders/$workOrderId/tasks'));
  for (final t in tasks) {
    if (t['id'] == taskId) return t;
  }
  return null;
}

Future<void> _storeTaskVersion(ReplayContext ctx, String taskId, Map<String, dynamic>? task) async {
  final version = (task?['version'] as num?)?.toInt();
  if (version == null) return;
  await (ctx.db.update(ctx.db.workOrderTasks)..where((t) => t.id.equals(taskId)))
      .write(WorkOrderTasksCompanion(serverVersion: Value(version)));
}

/// `PUT /work-orders/{id}/tasks/{taskId}` : case cochée (CHECK), valeur (MEASURE), commentaire.
Future<void> taskUpdateHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  final workOrderId = p['workOrderId'] as String;
  final taskId = p['taskId'] as String;
  final body = {'checked': p['checked'], 'measuredValue': p['measuredValue'], 'comment': p['comment']};
  try {
    final response = await ctx.api.put<Map<String, dynamic>>('/work-orders/$workOrderId/tasks/$taskId',
        data: {...body, 'version': await _taskVersion(op, ctx, workOrderId, taskId)});
    await _storeTaskVersion(ctx, taskId, response.data);
  } on ApiError catch (e) {
    if (e.code != _concurrentModification) rethrow;
    final task = await _fetchTask(ctx, workOrderId, taskId);
    if (task == null || !sameTask(task, body)) rethrow;
    await _storeTaskVersion(ctx, taskId, task);
  }
}

bool sameTask(Map<String, dynamic> task, Map<String, dynamic> body) {
  final checked = body['checked'];
  if (checked is bool && task['done'] != checked) return false;
  if (task['type'] == 'MEASURE' && parseNum(task['measuredValue']) != parseNum(body['measuredValue'])) return false;
  return _text(task['comment']) == _text(body['comment']);
}

/// Photo d'une étape PHOTO (`id` client) ; l'étape renvoyée donne sa nouvelle version.
Future<void> taskPhotoHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  final response = await ctx.api.upload<Map<String, dynamic>>(
      '/work-orders/${p['workOrderId']}/tasks/${p['taskId']}/photo', fileForm(p), query: {'id': p['id']});
  await _storeTaskVersion(ctx, p['taskId'] as String, response.data);
  await markUploaded(ctx, p['id'] as String, p['path'] as String?);
}

// ---- Consignation (EI-07) ----

Future<void> lockoutStepHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  await ctx.api.put<Map<String, dynamic>>('/work-orders/${p['workOrderId']}/lockout/steps/${p['stepId']}',
      data: {'checked': p['checked']});
}

/// Fin de consignation (rejouable : l'API renvoie l'état si elle est déjà terminée). Elle modifie l'OT :
/// sa nouvelle version est relue pour la transition qui suit.
Future<void> lockoutCompleteHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  final id = p['workOrderId'] as String;
  await ctx.api.post<Map<String, dynamic>>('/work-orders/$id/lockout/complete');
  await storeWorkOrderVersion(ctx, id, await _workOrderDetail(ctx, id));
}

// ---- Pièces (groupe par pièce, correction B) ----

/// Sortie ou retour sur l'OT avec l'`id` du mouvement (ADR 0013). Un refus `INSUFFICIENT_STOCK` met
/// l'opération en échec dans le groupe de la pièce : le rapport et le passage à Terminé partent quand même.
OperationHandler stockMovementHandler(String kind) => (op, p, ctx) async {
  final response = await ctx.api.post<Map<String, dynamic>>('/work-orders/${p['workOrderId']}/parts/$kind', data: {
    'id': p['id'],
    'partId': p['partId'],
    'quantity': p['quantity'],
    'occurredAt': ctx.phoneTime(p['occurredAt']),
  });
  await (ctx.db.update(ctx.db.stockMovements)..where((t) => t.id.equals(p['id'] as String)))
      .write(const StockMovementsCompanion(pending: Value(false)));
  final part = asMap(response.data?['part']);
  final available = parseNum(part['quantityAvailable']);
  if (available != null) {
    await (ctx.db.update(ctx.db.parts)..where((t) => t.id.equals(p['partId'] as String))).write(PartsCompanion(
      quantityAvailable: Value(available),
      belowMinimum: Value(part['belowMinimum'] as bool? ?? false),
    ));
  }
};

// ---- Demandes d'intervention ----

/// `POST /work-requests` avec l'`id` de la DI (création idempotente), source MOBILE.
Future<void> workRequestHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  final response = await ctx.api.post<Map<String, dynamic>>('/work-requests', data: {
    'id': p['id'],
    'equipmentId': p['equipmentId'],
    'description': p['description'],
    'urgency': p['urgency'],
    'equipmentStopped': p['equipmentStopped'],
    'observedAt': ctx.phoneTime(p['observedAt']),
    'symptomCodeId': p['symptomCodeId'],
    'source': 'MOBILE',
  });
  await (ctx.db.update(ctx.db.workRequests)..where((t) => t.id.equals(p['id'] as String))).write(WorkRequestsCompanion(
    pending: const Value(false),
    number: Value(response.data?['number'] as String?),
  ));
}

Future<void> workRequestPhotoHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  await ctx.api.upload<Map<String, dynamic>>('/work-requests/${p['workRequestId']}/photos', fileForm(p),
      query: {'id': p['id']});
  await markUploaded(ctx, p['id'] as String, p['path'] as String?);
}
