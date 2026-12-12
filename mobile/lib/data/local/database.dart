import 'package:drift/drift.dart';

import 'database.steps.dart';

part 'database.g.dart';

// Base locale du technicien (EF-43, ADR 0014). L'interface ne lit et n'écrit que ces tables ; seule la
// synchronisation parle à l'API. Horodatages : stockés en UTC (DateTime drift en millisecondes).
// Les colonnes `server_version` gardent la dernière version connue du serveur (verrouillage optimiste).

/// Utilisateur connecté et propriétaire de la base (un seul technicien par base locale).
@DataClassName('LocalUser')
class LocalUsers extends Table {
  TextColumn get id => text()();
  TextColumn get email => text()();
  TextColumn get firstName => text()();
  TextColumn get lastName => text()();
  TextColumn get siteId => text().nullable()();
  TextColumn get siteCode => text().nullable()();
  TextColumn get siteName => text().nullable()();
  TextColumn get rolesJson => text()();
  TextColumn get permissionsJson => text()();
  TextColumn get preferredLanguage => text().withDefault(const Constant('fr'))();

  @override
  Set<Column> get primaryKey => {id};
}

/// Clé / valeur : dernière synchro, erreur, écart d'horloge, propriétaire de la base.
@DataClassName('SyncStateEntry')
class SyncStateEntries extends Table {
  TextColumn get key => text()();
  TextColumn get value => text()();

  @override
  Set<Column> get primaryKey => {key};
}

@DataClassName('EquipmentItem')
class EquipmentItems extends Table {
  TextColumn get id => text()();
  TextColumn get code => text()();
  TextColumn get name => text()();
  TextColumn get family => text().nullable()();
  TextColumn get criticality => text().nullable()();
  TextColumn get status => text()();
  TextColumn get siteId => text().nullable()();
  TextColumn get siteCode => text().nullable()();
  TextColumn get areaName => text().nullable()();
  TextColumn get parentId => text().nullable()();
  TextColumn get brand => text().nullable()();
  TextColumn get model => text().nullable()();
  TextColumn get serialNumber => text().nullable()();
  /// Jeton du QR code (ADR 0006) : un scan est résolu ici, sans réseau (ENF-11).
  TextColumn get qrToken => text().nullable().unique()();
  IntColumn get serverVersion => integer().nullable()();
  /// Compteurs, historique, documents et pièces téléchargés (machines des OT ouverts ou scannées en ligne).
  DateTimeColumn get detailsSyncedAt => dateTime().nullable()();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('Meter')
class Meters extends Table {
  TextColumn get id => text()();
  TextColumn get equipmentId => text()();
  TextColumn get name => text()();
  /// COUNTER (ne recule jamais) ou GAUGE.
  TextColumn get kind => text()();
  TextColumn get unit => text()();
  RealColumn get currentValue => real().nullable()();
  DateTimeColumn get lastReadingAt => dateTime().nullable()();
  IntColumn get serverVersion => integer().nullable()();

  @override
  Set<Column> get primaryKey => {id};
}

/// Relevés saisis sur le téléphone (en attente d'envoi ou envoyés).
@DataClassName('MeterReading')
class MeterReadings extends Table {
  TextColumn get id => text()();
  TextColumn get meterId => text()();
  RealColumn get value => real()();
  /// Heure du téléphone ; corrigée de l'écart d'horloge à l'envoi.
  DateTimeColumn get readAt => dateTime()();
  BoolColumn get pending => boolean().withDefault(const Constant(true))();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('EquipmentDocument')
class EquipmentDocuments extends Table {
  TextColumn get id => text()();
  TextColumn get equipmentId => text()();
  TextColumn get docType => text().nullable()();
  TextColumn get title => text()();
  TextColumn get fileName => text()();
  TextColumn get contentType => text()();
  IntColumn get sizeBytes => integer()();
  /// Fichier en cache (null tant que le document n'a pas été ouvert) ; éviction LRU sur [lastOpenedAt].
  TextColumn get localPath => text().nullable()();
  DateTimeColumn get lastOpenedAt => dateTime().nullable()();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('EquipmentHistoryEntry')
class EquipmentHistoryEntries extends Table {
  TextColumn get id => text()();
  TextColumn get equipmentId => text()();
  /// WORK_REQUEST, WORK_ORDER ou PART_CONSUMPTION.
  TextColumn get kind => text()();
  DateTimeColumn get occurredAt => dateTime()();
  TextColumn get reference => text().nullable()();
  TextColumn get title => text().nullable()();
  TextColumn get status => text().nullable()();
  RealColumn get quantity => real().nullable()();

  @override
  Set<Column> get primaryKey => {id, equipmentId};
}

@DataClassName('WorkOrder')
class WorkOrders extends Table {
  TextColumn get id => text()();
  TextColumn get number => text()();
  TextColumn get title => text()();
  /// CORRECTIVE, PREVENTIVE…
  TextColumn get type => text()();
  /// LOW, MEDIUM, HIGH, CRITICAL.
  TextColumn get priority => text()();
  TextColumn get status => text()();
  TextColumn get equipmentId => text()();
  TextColumn get equipmentCode => text()();
  TextColumn get equipmentName => text()();
  TextColumn get equipmentCriticality => text().nullable()();
  TextColumn get areaName => text().nullable()();
  DateTimeColumn get plannedStart => dateTime().nullable()();
  DateTimeColumn get dueAt => dateTime().nullable()();
  IntColumn get estimatedMinutes => integer().nullable()();
  TextColumn get assigneesJson => text().withDefault(const Constant('[]'))();
  BoolColumn get lotoRequired => boolean().withDefault(const Constant(false))();
  BoolColumn get lotoCompleted => boolean().withDefault(const Constant(false))();
  DateTimeColumn get downtimeStart => dateTime().nullable()();
  DateTimeColumn get downtimeEnd => dateTime().nullable()();
  TextColumn get description => text().nullable()();
  TextColumn get symptomCodeId => text().nullable()();
  TextColumn get causeCodeId => text().nullable()();
  TextColumn get remedyCodeId => text().nullable()();
  TextColumn get actionReport => text().nullable()();
  /// Heure de remise en marche saisie sur le téléphone (envoyée avec le passage à DONE).
  DateTimeColumn get machineRestartedAt => dateTime().nullable()();
  TextColumn get allowedTransitionsJson => text().withDefault(const Constant('[]'))();
  TextColumn get preventivePlanName => text().nullable()();
  TextColumn get workRequestNumber => text().nullable()();
  IntColumn get tasksTotal => integer().withDefault(const Constant(0))();
  IntColumn get tasksDone => integer().withDefault(const Constant(0))();
  IntColumn get serverVersion => integer().nullable()();
  DateTimeColumn get serverUpdatedAt => dateTime().nullable()();
  /// Technicien retiré de l'OT (flux de synchro) alors que des saisies restent à envoyer : l'OT est gardé,
  /// avec le bandeau « retiré de cet OT », jusqu'à ce que la file soit vide pour lui.
  DateTimeColumn get removedAt => dateTime().nullable()();

  @override
  Set<Column> get primaryKey => {id};
}

/// Conflits de synchronisation du technicien (ADR 0015) : saisie gardée par le serveur, en attente de la
/// décision du responsable (OPEN) ou tranchée (RESOLVED).
@DataClassName('SyncConflictEntry')
class SyncConflicts extends Table {
  TextColumn get id => text()();
  TextColumn get workOrderId => text()();
  TextColumn get taskId => text().nullable()();
  /// FIELD, LATE_UPDATE, STATUS_ROLLBACK, CANCELLED_WORK, LATE_ADDITION ; null tant que seul l'en-tête
  /// `X-Sync-Conflict` est connu.
  TextColumn get kind => text().nullable()();
  TextColumn get field => text().nullable()();
  TextColumn get status => text().withDefault(const Constant('OPEN'))();
  /// KEEP_SERVER ou TAKE_MOBILE.
  TextColumn get resolution => text().nullable()();
  DateTimeColumn get seenAt => dateTime()();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('WorkOrderTask')
class WorkOrderTasks extends Table {
  TextColumn get id => text()();
  TextColumn get workOrderId => text()();
  IntColumn get position => integer()();
  /// CHECK, MEASURE ou PHOTO.
  TextColumn get type => text()();
  TextColumn get label => text()();
  TextColumn get unit => text().nullable()();
  RealColumn get minValue => real().nullable()();
  RealColumn get maxValue => real().nullable()();
  RealColumn get measuredValue => real().nullable()();
  BoolColumn get done => boolean().withDefault(const Constant(false))();
  BoolColumn get outOfRange => boolean().withDefault(const Constant(false))();
  TextColumn get comment => text().nullable()();
  TextColumn get photoAttachmentId => text().nullable()();
  IntColumn get serverVersion => integer().nullable()();

  @override
  Set<Column> get primaryKey => {id};
}

/// Étapes de consignation copiées sur l'OT (EI-07).
@DataClassName('LockoutStep')
class LockoutSteps extends Table {
  TextColumn get id => text()();
  TextColumn get workOrderId => text()();
  IntColumn get position => integer()();
  TextColumn get labelFr => text()();
  TextColumn get labelAr => text().nullable()();
  BoolColumn get checked => boolean().withDefault(const Constant(false))();
  DateTimeColumn get checkedAt => dateTime().nullable()();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('LaborEntry')
class LaborEntries extends Table {
  TextColumn get id => text()();
  TextColumn get workOrderId => text()();
  TextColumn get technicianId => text().nullable()();
  TextColumn get technicianName => text().nullable()();
  DateTimeColumn get startedAt => dateTime()();
  /// Null : chronomètre en cours sur le téléphone.
  DateTimeColumn get finishedAt => dateTime().nullable()();
  TextColumn get notes => text().nullable()();
  BoolColumn get pending => boolean().withDefault(const Constant(false))();

  @override
  Set<Column> get primaryKey => {id};
}

/// Photos, signature, preuve de consignation : fichier local en attente ou pièce jointe du serveur.
@DataClassName('Attachment')
class Attachments extends Table {
  TextColumn get id => text()();
  TextColumn get workOrderId => text().nullable()();
  TextColumn get workRequestId => text().nullable()();
  TextColumn get taskId => text().nullable()();
  TextColumn get kind => text()();
  TextColumn get fileName => text().nullable()();
  TextColumn get localPath => text().nullable()();
  IntColumn get sizeBytes => integer().nullable()();
  BoolColumn get uploaded => boolean().withDefault(const Constant(true))();
  DateTimeColumn get createdAt => dateTime()();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('FailureCode')
class FailureCodes extends Table {
  TextColumn get id => text()();
  /// SYMPTOM, CAUSE ou REMEDY.
  TextColumn get type => text()();
  TextColumn get code => text()();
  TextColumn get labelFr => text()();
  TextColumn get labelAr => text().nullable()();
  TextColumn get equipmentFamily => text().nullable()();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('Part')
class Parts extends Table {
  TextColumn get id => text()();
  TextColumn get reference => text()();
  TextColumn get name => text()();
  TextColumn get unit => text()();
  /// Disponible connu à la dernière synchro (indicatif : le stock est calculé par le serveur).
  RealColumn get quantityAvailable => real().nullable()();
  BoolColumn get belowMinimum => boolean().withDefault(const Constant(false))();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('EquipmentPart')
class EquipmentParts extends Table {
  TextColumn get equipmentId => text()();
  TextColumn get partId => text()();

  @override
  Set<Column> get primaryKey => {equipmentId, partId};
}

@DataClassName('WorkOrderPartLine')
class WorkOrderPartLines extends Table {
  TextColumn get workOrderId => text()();
  TextColumn get partId => text()();
  RealColumn get quantityReserved => real().withDefault(const Constant(0))();
  /// Sorties nettes connues du serveur.
  RealColumn get quantityIssued => real().withDefault(const Constant(0))();

  @override
  Set<Column> get primaryKey => {workOrderId, partId};
}

/// Sorties et retours saisis sur le téléphone : des mouvements, jamais une quantité de stock (§7.1).
@DataClassName('StockMovement')
class StockMovements extends Table {
  TextColumn get id => text()();
  TextColumn get workOrderId => text()();
  TextColumn get partId => text()();
  /// ISSUE ou RETURN.
  TextColumn get type => text()();
  RealColumn get quantity => real()();
  DateTimeColumn get occurredAt => dateTime()();
  BoolColumn get pending => boolean().withDefault(const Constant(true))();

  @override
  Set<Column> get primaryKey => {id};
}

@DataClassName('WorkRequest')
class WorkRequests extends Table {
  TextColumn get id => text()();
  TextColumn get equipmentId => text()();
  TextColumn get description => text()();
  TextColumn get urgency => text()();
  BoolColumn get equipmentStopped => boolean()();
  DateTimeColumn get observedAt => dateTime()();
  TextColumn get number => text().nullable()();
  BoolColumn get pending => boolean().withDefault(const Constant(true))();

  @override
  Set<Column> get primaryKey => {id};
}

/// File d'opérations à envoyer (EF-43, ENF-03, ADR 0014 §2). Rejouée dans l'ordre de [seq].
@DataClassName('PendingOperation')
class PendingOperations extends Table {
  /// Ordre local strict.
  IntColumn get seq => integer().autoIncrement()();
  /// UUID v7 de l'opération.
  TextColumn get id => text().unique()();
  TextColumn get type => text()();
  TextColumn get entityType => text()();
  TextColumn get entityId => text()();
  /// Groupe de blocage : `work-order:<id>`, `part:<id>`, `meter:<id>`… Une opération refusée bloque les
  /// suivantes de son groupe, pas les autres.
  TextColumn get groupId => text()();
  /// Groupe d'envoi (phase 7, ADR 0015) : ses opérations partent dans l'ordre de [seq], une à la fois ; des
  /// groupes différents partent en parallèle. Toutes les opérations d'un OT (pièces comprises) partagent
  /// `work-order:<id>`. Null = [groupId] (opérations antérieures à la phase 7).
  TextColumn get sendGroup => text().nullable()();
  IntColumn get baseVersion => integer().nullable()();
  TextColumn get payload => text()();
  DateTimeColumn get createdAt => dateTime()();
  IntColumn get attempts => integer().withDefault(const Constant(0))();
  TextColumn get lastError => text().nullable()();
  TextColumn get lastErrorCode => text().nullable()();
  /// PENDING ou FAILED.
  TextColumn get state => text().withDefault(const Constant('PENDING'))();
}

@DriftDatabase(
  tables: [
    LocalUsers,
    SyncStateEntries,
    EquipmentItems,
    Meters,
    MeterReadings,
    EquipmentDocuments,
    EquipmentHistoryEntries,
    WorkOrders,
    WorkOrderTasks,
    LockoutSteps,
    LaborEntries,
    Attachments,
    FailureCodes,
    Parts,
    EquipmentParts,
    WorkOrderPartLines,
    StockMovements,
    WorkRequests,
    PendingOperations,
    SyncConflicts,
  ],
)
class AppDatabase extends _$AppDatabase {
  AppDatabase(super.executor);

  @override
  int get schemaVersion => 2;

  @override
  MigrationStrategy get migration => MigrationStrategy(
    onUpgrade: stepByStep(
      // v2 (phase 7b, ADR 0015) : groupe d'envoi, OT retiré, conflits de synchronisation.
      from1To2: (m, schema) async {
        await m.addColumn(schema.pendingOperations, schema.pendingOperations.sendGroup);
        await m.addColumn(schema.workOrders, schema.workOrders.removedAt);
        await m.createTable(schema.syncConflicts);
      },
    ),
  );

  /// Tables du cache de lecture, vidées quand un autre technicien prend le téléphone sans opération en
  /// attente (ADR 0014 §4). Jamais [pendingOperations] ni les saisies locales en attente.
  List<TableInfo<Table, Object?>> get readCacheTables => [
    localUsers,
    equipmentItems,
    meters,
    meterReadings,
    equipmentDocuments,
    equipmentHistoryEntries,
    workOrders,
    workOrderTasks,
    lockoutSteps,
    laborEntries,
    attachments,
    failureCodes,
    parts,
    equipmentParts,
    workOrderPartLines,
    stockMovements,
    workRequests,
    syncConflicts,
  ];

  Future<String?> readState(String key) async {
    final row = await (select(syncStateEntries)..where((t) => t.key.equals(key))).getSingleOrNull();
    return row?.value;
  }

  Future<void> writeState(String key, String? value) async {
    if (value == null) {
      await (delete(syncStateEntries)..where((t) => t.key.equals(key))).go();
    } else {
      await into(syncStateEntries).insertOnConflictUpdate(SyncStateEntry(key: key, value: value));
    }
  }

  Stream<String?> watchState(String key) =>
      (select(syncStateEntries)..where((t) => t.key.equals(key))).watchSingleOrNull().map((r) => r?.value);
}

/// Clés de [SyncStateEntries].
class SyncKeys {
  SyncKeys._();

  static const ownerUserId = 'owner_user_id';
  static const ownerName = 'owner_name';
  static const ownerEmail = 'owner_email';
  static const lastSyncAt = 'last_sync_at';
  static const lastSyncError = 'last_sync_error';
  static const clockOffsetMs = 'clock_offset_ms';
  static const transitionsContract = 'work_order_transitions';
  static const pushToken = 'push_token';
  /// Curseur du flux `GET /api/sync/changes` (ADR 0015) ; absent = prochain téléchargement complet.
  static const changesCursor = 'changes_cursor';
}
