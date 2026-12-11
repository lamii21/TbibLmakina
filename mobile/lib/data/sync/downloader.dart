import 'dart:convert';

import 'package:drift/drift.dart';

import '../local/database.dart';
import '../queue/pending_operation_queue.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';
import 'json.dart';

/// Statuts d'OT téléchargés : ouverts, plus Terminé (en attente de clôture par le responsable).
const downloadedStatuses = 'NEW,PLANNED,IN_PROGRESS,WAITING_PARTS,DONE';

/// Téléchargement complet du périmètre du technicien (phase 6, ADR 0014 §3). Un objet qui a des
/// opérations en attente garde ses valeurs locales. La phase 7 le remplacera par un flux incrémental.
class Downloader {
  Downloader(this._api, this._db, this._queue);

  final ApiClient _api;
  final AppDatabase _db;
  final PendingOperationQueue _queue;

  Future<void> pull() async {
    final me = await _profile();
    await _transitions();
    await _failureCodes();
    await _equipment(me.siteId);
    final equipmentIds = await _workOrders();
    await forEachLimited(equipmentIds, 4, equipmentDetails);
  }

  Future<LocalUser> _profile() async {
    final me = await _api.get<Map<String, dynamic>>('/auth/me');
    final user = localUserFromMe(me);
    await _db.into(_db.localUsers).insertOnConflictUpdate(user);
    return user;
  }

  /// Tableau des transitions (contrat de l'API) : mis en cache pour la copie restreinte hors ligne.
  Future<void> _transitions() async {
    try {
      final contract = await _api.get<Map<String, dynamic>>('/meta/work-order-transitions');
      await _db.writeState(SyncKeys.transitionsContract, jsonEncode(contract));
    } on ApiError catch (e) {
      if (e.status != 404) rethrow; // API antérieure à la phase 6 : la copie embarquée suffit
    }
  }

  Future<void> _failureCodes() async {
    final codes = asList(await _api.get<List<dynamic>>('/failure-codes'));
    await _db.transaction(() async {
      await _db.delete(_db.failureCodes).go();
      await _db.batch((b) => b.insertAll(_db.failureCodes, codes.map((c) => FailureCodesCompanion.insert(
            id: c['id'] as String,
            type: c['type'] as String,
            code: c['code'] as String,
            labelFr: c['labelFr'] as String,
            labelAr: Value(c['labelAr'] as String?),
            equipmentFamily: Value(c['equipmentFamily'] as String?),
          ))));
    });
  }

  /// Tous les équipements du site, avec leur jeton de QR (scan hors ligne, ENF-11).
  Future<void> _equipment(String? siteId) async {
    var page = 0;
    var totalPages = 1;
    while (page < totalPages) {
      final data = await _api.get<Map<String, dynamic>>('/equipment', query: {
        'page': page,
        'size': 100,
        'sort': 'code,asc',
        'siteId': ?siteId,
      });
      totalPages = (data['totalPages'] as num?)?.toInt() ?? 1;
      final items = asList(data['content']);
      await _db.batch((b) {
        for (final e in items) {
          b.insert(_db.equipmentItems, equipmentCompanion(e), onConflict: DoUpdate((_) => equipmentCompanion(e)));
        }
      });
      page++;
    }
  }

  /// Mes OT (l'API ne renvoie que ceux du technicien) ; renvoie les machines concernées.
  Future<Set<String>> _workOrders() async {
    final data = await _api.get<Map<String, dynamic>>('/work-orders', query: {
      'status': downloadedStatuses,
      'size': 100,
      'sort': 'plannedStart,asc',
    });
    final summaries = asList(data['content']);
    final pendingGroups = await _queue.pendingGroups();
    final serverIds = <String>{};
    final equipmentIds = <String>{};
    final toFetch = <String>[];
    for (final s in summaries) {
      final id = s['id'] as String;
      serverIds.add(id);
      final equipmentId = idOf(s['equipment']);
      if (equipmentId != null) equipmentIds.add(equipmentId);
      if (!pendingGroups.contains(OperationGroup.workOrder(id))) toFetch.add(id);
    }
    await forEachLimited(toFetch, 4, _workOrderDetail);
    // OT clôturés, annulés ou réaffectés depuis : retirés, sauf s'ils ont des saisies non envoyées.
    final local = await _db.select(_db.workOrders).get();
    for (final wo in local) {
      if (!serverIds.contains(wo.id) && !pendingGroups.contains(OperationGroup.workOrder(wo.id))) {
        await deleteWorkOrder(wo.id);
      }
    }
    return equipmentIds;
  }

  Future<void> _workOrderDetail(String id) async {
    final detail = await _api.get<Map<String, dynamic>>('/work-orders/$id');
    final tasksTotal = (asMap(detail['tasks'])['total'] as num?)?.toInt() ?? 0;
    final tasks = tasksTotal > 0 ? asList(await _api.get<List<dynamic>>('/work-orders/$id/tasks')) : const <Map<String, dynamic>>[];
    final parts = asMap(await _api.get<Map<String, dynamic>>('/work-orders/$id/parts'));
    await _db.transaction(() async {
      final wo = workOrderCompanion(detail);
      await _db.into(_db.workOrders).insert(wo, onConflict: DoUpdate((_) => wo));
      await (_db.delete(_db.workOrderTasks)..where((t) => t.workOrderId.equals(id))).go();
      for (final t in tasks) {
        await _db.into(_db.workOrderTasks).insert(taskCompanion(id, t));
      }
      await (_db.delete(_db.lockoutSteps)..where((t) => t.workOrderId.equals(id))).go();
      for (final s in asList(asMap(detail['lockout'])['steps'])) {
        await _db.into(_db.lockoutSteps).insert(LockoutStepsCompanion.insert(
          id: s['id'] as String,
          workOrderId: id,
          position: (s['position'] as num).toInt(),
          labelFr: s['labelFr'] as String,
          labelAr: Value(s['labelAr'] as String?),
          checked: Value(s['checkedAt'] != null),
          checkedAt: Value(parseDate(s['checkedAt'])),
        ));
      }
      await (_db.delete(_db.laborEntries)..where((t) => t.workOrderId.equals(id) & t.pending.equals(false))).go();
      for (final l in asList(detail['labor'])) {
        await _db.into(_db.laborEntries).insertOnConflictUpdate(LaborEntriesCompanion.insert(
          id: l['id'] as String,
          workOrderId: id,
          technicianId: Value(idOf(l['technician'])),
          technicianName: Value(asMap(l['technician'])['name'] as String?),
          startedAt: parseDate(l['startedAt'])!,
          finishedAt: Value(parseDate(l['finishedAt'])),
          notes: Value(l['notes'] as String?),
        ));
      }
      await (_db.delete(_db.attachments)..where((t) => t.workOrderId.equals(id) & t.uploaded.equals(true))).go();
      for (final a in asList(detail['attachments'])) {
        await _db.into(_db.attachments).insertOnConflictUpdate(AttachmentsCompanion.insert(
          id: a['id'] as String,
          workOrderId: Value(id),
          kind: a['kind'] as String,
          fileName: Value(a['fileName'] as String?),
          sizeBytes: Value((a['sizeBytes'] as num?)?.toInt()),
          createdAt: parseDate(a['createdAt']) ?? DateTime.now().toUtc(),
        ));
      }
      await (_db.delete(_db.workOrderPartLines)..where((t) => t.workOrderId.equals(id))).go();
      // Mouvements acquittés : déjà comptés dans les sorties nettes du serveur.
      await (_db.delete(_db.stockMovements)..where((t) => t.workOrderId.equals(id) & t.pending.equals(false))).go();
      for (final line in asList(parts['lines'])) {
        final partId = line['partId'] as String;
        await _upsertPart(partId, line['reference'] as String, line['name'] as String, line['unit'] as String,
            parseNum(line['quantityAvailable']), null);
        await _db.into(_db.workOrderPartLines).insert(WorkOrderPartLinesCompanion.insert(
          workOrderId: id,
          partId: partId,
          quantityReserved: Value(parseNum(line['quantityReserved']) ?? 0),
          quantityIssued: Value(parseNum(line['quantityIssued']) ?? 0),
        ));
      }
    });
  }

  /// Compteurs, historique récent, documents et pièces compatibles d'une machine (« dossier médical »).
  Future<void> equipmentDetails(String equipmentId) async {
    final meters = asList(await _api.get<List<dynamic>>('/equipment/$equipmentId/meters'));
    final documents = asList(await _api.get<List<dynamic>>('/equipment/$equipmentId/documents'));
    final history = asMap(await _api.get<Map<String, dynamic>>('/equipment/$equipmentId/history'));
    final parts = asList(await _api.get<List<dynamic>>('/equipment/$equipmentId/parts'));
    final pendingGroups = await _queue.pendingGroups();
    await _db.transaction(() async {
      for (final m in meters) {
        final id = m['id'] as String;
        if (pendingGroups.contains(OperationGroup.meter(id))) continue; // relevé local pas encore envoyé
        await _db.into(_db.meters).insertOnConflictUpdate(MetersCompanion.insert(
          id: id,
          equipmentId: equipmentId,
          name: m['name'] as String,
          kind: m['kind'] as String,
          unit: m['unit'] as String,
          currentValue: Value(parseNum(m['currentValue'])),
          lastReadingAt: Value(parseDate(m['lastReadingAt'])),
          serverVersion: Value((m['version'] as num?)?.toInt()),
        ));
      }
      final keepPaths = {
        for (final d in await (_db.select(_db.equipmentDocuments)..where((t) => t.equipmentId.equals(equipmentId))).get())
          d.id: d,
      };
      await (_db.delete(_db.equipmentDocuments)..where((t) => t.equipmentId.equals(equipmentId))).go();
      for (final d in documents) {
        final previous = keepPaths[d['id']];
        await _db.into(_db.equipmentDocuments).insert(EquipmentDocumentsCompanion.insert(
          id: d['id'] as String,
          equipmentId: equipmentId,
          docType: Value(d['docType'] as String?),
          title: (d['title'] as String?) ?? (d['fileName'] as String),
          fileName: d['fileName'] as String,
          contentType: d['contentType'] as String,
          sizeBytes: (d['sizeBytes'] as num).toInt(),
          localPath: Value(previous?.localPath),
          lastOpenedAt: Value(previous?.lastOpenedAt),
        ));
      }
      await (_db.delete(_db.equipmentHistoryEntries)..where((t) => t.equipmentId.equals(equipmentId))).go();
      for (final event in asList(history['events']).take(20)) {
        await _db.into(_db.equipmentHistoryEntries).insertOnConflictUpdate(EquipmentHistoryEntriesCompanion.insert(
          id: event['id'] as String,
          equipmentId: equipmentId,
          kind: event['type'] as String,
          occurredAt: parseDate(event['occurredAt'])!,
          reference: Value(event['reference'] as String?),
          title: Value(event['title'] as String?),
          status: Value(event['status'] as String?),
          quantity: Value(parseNum(event['quantity'])),
        ));
      }
      await (_db.delete(_db.equipmentParts)..where((t) => t.equipmentId.equals(equipmentId))).go();
      for (final part in parts) {
        final partId = part['id'] as String;
        await _upsertPart(partId, part['reference'] as String, part['name'] as String, part['unit'] as String,
            parseNum(part['quantityAvailable']), part['belowMinimum'] as bool?);
        await _db.into(_db.equipmentParts).insert(EquipmentPartsCompanion.insert(equipmentId: equipmentId, partId: partId));
      }
      await (_db.update(_db.equipmentItems)..where((t) => t.id.equals(equipmentId)))
          .write(EquipmentItemsCompanion(detailsSyncedAt: Value(DateTime.now().toUtc())));
    });
  }

  Future<void> _upsertPart(String id, String reference, String name, String unit, double? available, bool? below) async {
    await _db.into(_db.parts).insertOnConflictUpdate(PartsCompanion.insert(
      id: id,
      reference: reference,
      name: name,
      unit: unit,
      quantityAvailable: Value(available),
      belowMinimum: Value(below ?? false),
    ));
  }

  Future<void> deleteWorkOrder(String id) => _db.transaction(() async {
    await (_db.delete(_db.workOrderTasks)..where((t) => t.workOrderId.equals(id))).go();
    await (_db.delete(_db.lockoutSteps)..where((t) => t.workOrderId.equals(id))).go();
    await (_db.delete(_db.laborEntries)..where((t) => t.workOrderId.equals(id))).go();
    await (_db.delete(_db.attachments)..where((t) => t.workOrderId.equals(id))).go();
    await (_db.delete(_db.workOrderPartLines)..where((t) => t.workOrderId.equals(id))).go();
    await (_db.delete(_db.stockMovements)..where((t) => t.workOrderId.equals(id) & t.pending.equals(false))).go();
    await (_db.delete(_db.workOrders)..where((t) => t.id.equals(id))).go();
  });
}

LocalUser localUserFromMe(Map<String, dynamic> me) {
  final site = asMap(me['site']);
  return LocalUser(
    id: me['id'] as String,
    email: me['email'] as String,
    firstName: (me['firstName'] as String?) ?? '',
    lastName: (me['lastName'] as String?) ?? '',
    siteId: site['id'] as String?,
    siteCode: site['code'] as String?,
    siteName: site['name'] as String?,
    rolesJson: jsonEncode(me['roles'] ?? const []),
    permissionsJson: jsonEncode(me['permissions'] ?? const []),
    preferredLanguage: (me['preferredLanguage'] as String?) ?? 'fr',
  );
}

EquipmentItemsCompanion equipmentCompanion(Map<String, dynamic> e) => EquipmentItemsCompanion(
  id: Value(e['id'] as String),
  code: Value(e['code'] as String),
  name: Value(e['name'] as String),
  family: Value(e['family'] as String?),
  criticality: Value(e['criticality'] as String?),
  status: Value((e['status'] as String?) ?? 'RUNNING'),
  siteId: Value(idOf(e['site'])),
  siteCode: Value(asMap(e['site'])['code'] as String?),
  areaName: Value(asMap(e['area'])['name'] as String?),
  parentId: Value(idOf(e['parent'])),
  brand: Value(e['brand'] as String?),
  model: Value(e['model'] as String?),
  serialNumber: Value(e['serialNumber'] as String?),
  qrToken: Value(e['qrToken'] as String?),
  serverVersion: Value((e['version'] as num?)?.toInt()),
);

WorkOrdersCompanion workOrderCompanion(Map<String, dynamic> detail) {
  final s = asMap(detail['summary']);
  final equipment = asMap(s['equipment']);
  final tasks = asMap(detail['tasks']);
  return WorkOrdersCompanion(
    id: Value(s['id'] as String),
    number: Value(s['number'] as String),
    title: Value(s['title'] as String),
    type: Value(s['type'] as String),
    priority: Value(s['priority'] as String),
    status: Value(s['status'] as String),
    equipmentId: Value(equipment['id'] as String),
    equipmentCode: Value(equipment['code'] as String),
    equipmentName: Value(equipment['name'] as String),
    equipmentCriticality: Value(equipment['criticality'] as String?),
    areaName: Value(equipment['areaName'] as String?),
    plannedStart: Value(parseDate(s['plannedStart'])),
    dueAt: Value(parseDate(s['dueAt'])),
    estimatedMinutes: Value((s['estimatedMinutes'] as num?)?.toInt()),
    assigneesJson: Value(jsonEncode(s['assignees'] ?? const [])),
    lotoRequired: Value(s['lotoRequired'] as bool? ?? false),
    lotoCompleted: Value(s['lotoCompleted'] as bool? ?? false),
    downtimeStart: Value(parseDate(s['downtimeStart'])),
    downtimeEnd: Value(parseDate(s['downtimeEnd'])),
    description: Value(detail['description'] as String?),
    symptomCodeId: Value(idOf(detail['symptomCode'])),
    causeCodeId: Value(idOf(detail['causeCode'])),
    remedyCodeId: Value(idOf(detail['remedyCode'])),
    actionReport: Value(detail['actionReport'] as String?),
    allowedTransitionsJson: Value(jsonEncode(s['allowedTransitions'] ?? const [])),
    preventivePlanName: Value(asMap(detail['preventivePlan'])['name'] as String?),
    workRequestNumber: Value(detail['workRequestNumber'] as String?),
    tasksTotal: Value((tasks['total'] as num?)?.toInt() ?? 0),
    tasksDone: Value((tasks['done'] as num?)?.toInt() ?? 0),
    serverVersion: Value((s['version'] as num?)?.toInt()),
    serverUpdatedAt: Value(parseDate(s['updatedAt'])),
  );
}

WorkOrderTasksCompanion taskCompanion(String workOrderId, Map<String, dynamic> t) => WorkOrderTasksCompanion.insert(
  id: t['id'] as String,
  workOrderId: workOrderId,
  position: (t['position'] as num).toInt(),
  type: t['type'] as String,
  label: t['label'] as String,
  unit: Value(t['unit'] as String?),
  minValue: Value(parseNum(t['minValue'])),
  maxValue: Value(parseNum(t['maxValue'])),
  measuredValue: Value(parseNum(t['measuredValue'])),
  done: Value(t['done'] as bool? ?? false),
  outOfRange: Value(t['outOfRange'] as bool? ?? false),
  comment: Value(t['comment'] as String?),
  photoAttachmentId: Value(idOf(t['photo'])),
  serverVersion: Value((t['version'] as num?)?.toInt()),
);
