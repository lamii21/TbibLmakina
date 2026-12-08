import 'package:drift/drift.dart';

import '../../core/ids.dart';
import '../../core/qr.dart';
import '../local/database.dart';
import '../queue/pending_operation_queue.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';
import '../sync/downloader.dart';

/// QR illisible ou équipement inconnu (ni en local, ni sur le serveur).
class EquipmentNotFound implements Exception {
  const EquipmentNotFound({this.offline = false});

  /// Inconnu en local et pas de réseau pour demander au serveur.
  final bool offline;
}

/// Relevé refusé avant envoi : un compteur ne recule jamais (EF-06, `METER_READING_DECREASING`).
class ReadingDecreasing implements Exception {
  const ReadingDecreasing(this.previous);

  final double previous;
}

/// Compteur `COUNTER` : le relevé doit être ≥ au dernier connu (serveur ou saisi sur le téléphone).
bool readingAccepted({required String kind, required double value, double? previous}) =>
    kind != 'COUNTER' || previous == null || value >= previous;

class EquipmentRepository {
  EquipmentRepository(this._db, this._queue, {this._api, this._downloader,
      DateTime Function()? now})
    : _now = now ?? DateTime.now;

  final AppDatabase _db;
  final PendingOperationQueue _queue;
  final ApiClient? _api;
  final Downloader? _downloader;
  final DateTime Function() _now;

  /// Résout un scan : d'abord la base locale (hors ligne, ENF-11), sinon le serveur si le réseau est là.
  /// La saisie manuelle accepte aussi le code de la machine (étiquette abîmée).
  Future<EquipmentItem> resolveQr(String raw) async {
    final byCode = await (_db.select(_db.equipmentItems)..where((t) => t.code.equals(raw.trim().toUpperCase()))..limit(1))
        .getSingleOrNull();
    if (byCode != null) return byCode;
    final token = qrTokenFrom(raw);
    if (token == null) throw const EquipmentNotFound();
    final local = await (_db.select(_db.equipmentItems)..where((t) => t.qrToken.equals(token))).getSingleOrNull();
    if (local != null) return local;
    final api = _api;
    if (api == null) throw const EquipmentNotFound(offline: true);
    try {
      final data = await api.get<Map<String, dynamic>>('/equipment/by-qr/${Uri.encodeComponent(token)}');
      final companion = equipmentCompanion(data);
      await _db.into(_db.equipmentItems).insert(companion, onConflict: DoUpdate((_) => companion));
      final id = data['id'] as String;
      try {
        await _downloader?.equipmentDetails(id);
      } on ApiError {
        // La fiche s'affiche sans compteurs ni historique ; la prochaine synchro complétera.
      }
      return (await get(id))!;
    } on ApiError catch (e) {
      if (e.isNetwork) throw const EquipmentNotFound(offline: true);
      if (e.status == 404) throw const EquipmentNotFound();
      rethrow;
    }
  }

  Future<EquipmentItem?> get(String id) =>
      (_db.select(_db.equipmentItems)..where((t) => t.id.equals(id))).getSingleOrNull();

  Stream<EquipmentItem?> watch(String id) =>
      (_db.select(_db.equipmentItems)..where((t) => t.id.equals(id))).watchSingleOrNull();

  Stream<List<Meter>> watchMeters(String equipmentId) => (_db.select(_db.meters)
        ..where((t) => t.equipmentId.equals(equipmentId))
        ..orderBy([(t) => OrderingTerm.asc(t.name)]))
      .watch();

  Stream<List<EquipmentHistoryEntry>> watchHistory(String equipmentId) => (_db.select(_db.equipmentHistoryEntries)
        ..where((t) => t.equipmentId.equals(equipmentId))
        ..orderBy([(t) => OrderingTerm.desc(t.occurredAt)])
        ..limit(20))
      .watch();

  Stream<List<EquipmentDocument>> watchDocuments(String equipmentId) => (_db.select(_db.equipmentDocuments)
        ..where((t) => t.equipmentId.equals(equipmentId))
        ..orderBy([(t) => OrderingTerm.asc(t.title)]))
      .watch();

  Stream<List<Part>> watchParts(String equipmentId) {
    final query = _db.select(_db.parts).join([
      innerJoin(_db.equipmentParts, _db.equipmentParts.partId.equalsExp(_db.parts.id)),
    ])
      ..where(_db.equipmentParts.equipmentId.equals(equipmentId))
      ..orderBy([OrderingTerm.asc(_db.parts.reference)]);
    return query.watch().map((rows) => [for (final row in rows) row.readTable(_db.parts)]);
  }

  /// Saisit un relevé (EF-06) : écriture locale et opération de la file dans la même transaction.
  /// L'heure est celle du téléphone ; elle est corrigée de l'écart d'horloge à l'envoi.
  Future<MeterReading> recordReading(Meter meter, double value) async {
    return _db.transaction(() async {
      final current = await (_db.select(_db.meters)..where((t) => t.id.equals(meter.id))).getSingle();
      if (!readingAccepted(kind: current.kind, value: value, previous: current.currentValue)) {
        throw ReadingDecreasing(current.currentValue!);
      }
      final reading = MeterReading(id: newId(), meterId: meter.id, value: value, readAt: _now().toUtc(), pending: true);
      await _db.into(_db.meterReadings).insert(reading);
      await (_db.update(_db.meters)..where((t) => t.id.equals(meter.id))).write(MetersCompanion(
        currentValue: Value(value),
        lastReadingAt: Value(reading.readAt),
      ));
      await _queue.enqueue(
        type: OperationType.meterReadingCreate,
        entityType: 'MeterReading',
        entityId: reading.id,
        groupId: OperationGroup.meter(meter.id),
        payload: {
          'id': reading.id,
          'meterId': meter.id,
          'value': value,
          'readAt': reading.readAt.toIso8601String(),
        },
      );
      return reading;
    });
  }
}
