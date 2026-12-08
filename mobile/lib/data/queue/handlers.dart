import 'package:drift/drift.dart';

import '../local/database.dart';
import 'operation_replayer.dart';
import 'pending_operation_queue.dart';

/// Gestionnaires des opérations de la file. La phase 6b ajoute ceux de l'exécution des OT.
Map<String, OperationHandler> operationHandlers() => {
  OperationType.meterReadingCreate: meterReadingHandler,
};

/// `POST /api/meters/{id}/readings` avec l'`id` du relevé : rejouable sans doublon (ADR 0005).
Future<void> meterReadingHandler(PendingOperation op, Map<String, dynamic> p, ReplayContext ctx) async {
  await ctx.api.post<Map<String, dynamic>>('/meters/${p['meterId']}/readings', data: {
    'id': p['id'],
    'value': p['value'],
    'readAt': ctx.phoneTime(p['readAt'] as String?),
  });
  await (ctx.db.update(ctx.db.meterReadings)..where((t) => t.id.equals(p['id'] as String)))
      .write(const MeterReadingsCompanion(pending: Value(false)));
}
