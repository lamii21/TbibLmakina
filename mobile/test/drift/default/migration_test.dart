// Migrations de la base locale (phase 7b, ADR 0015). Schémas figés par `dart run drift_dev make-migrations`
// dans drift_schemas/ ; à relancer après chaque changement de schéma (nouvelle version + étape from<N>To<N+1>).
import 'package:drift/drift.dart';
import 'package:drift_dev/api/migrations_native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';

import 'generated/schema.dart';
import 'generated/schema_v1.dart' as v1;
import 'generated/schema_v2.dart' as v2;

void main() {
  driftRuntimeOptions.dontWarnAboutMultipleDatabases = true;
  late SchemaVerifier verifier;

  setUpAll(() {
    verifier = SchemaVerifier(GeneratedHelper());
  });

  group('schéma migré identique au schéma déclaré', () {
    const versions = GeneratedHelper.versions;
    for (final (i, fromVersion) in versions.indexed) {
      for (final toVersion in versions.skip(i + 1)) {
        test('v$fromVersion → v$toVersion', () async {
          final schema = await verifier.schemaAt(fromVersion);
          final db = AppDatabase(schema.newConnection());
          await verifier.migrateAndValidate(db, toVersion);
          await db.close();
        });
      }
    }
  });

  test('v1 → v2 : les opérations en attente de la phase 6 survivent, sans groupe d\'envoi (= groupe de blocage)',
      () async {
    // Dates stockées en texte ISO 8601 (build.yaml) : les schémas figés les voient comme du texte.
    const createdAt = '2026-12-08T09:00:00.000Z';
    const payload = '{"workOrderId":"wo1","to":"DONE"}';
    await verifier.testWithDataIntegrity(
      oldVersion: 1,
      newVersion: 2,
      createOld: v1.DatabaseAtV1.new,
      createNew: v2.DatabaseAtV2.new,
      openTestedDatabase: AppDatabase.new,
      createItems: (batch, oldDb) {
        batch.insertAll(oldDb.pendingOperations, [
          v1.PendingOperationsData(seq: 1, id: 'op1', type: 'WORK_ORDER_TRANSITION', entityType: 'WorkOrder',
              entityId: 'wo1', groupId: 'work-order:wo1', baseVersion: 4, payload: payload, createdAt: createdAt,
              attempts: 0, state: 'PENDING'),
        ]);
      },
      validateItems: (newDb) async {
        expect(await newDb.select(newDb.pendingOperations).get(), [
          v2.PendingOperationsData(seq: 1, id: 'op1', type: 'WORK_ORDER_TRANSITION', entityType: 'WorkOrder',
              entityId: 'wo1', groupId: 'work-order:wo1', baseVersion: 4, payload: payload, createdAt: createdAt,
              attempts: 0, state: 'PENDING'),
        ]);
        expect(await newDb.select(newDb.syncConflicts).get(), isEmpty);
      },
    );
  });
}
