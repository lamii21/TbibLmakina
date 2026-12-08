import 'package:flutter/material.dart' hide Badge;
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/providers.dart';
import '../../core/time.dart';
import '../../data/local/database.dart';
import '../../data/queue/pending_operation_queue.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import 'sync_feedback.dart';

/// État de la file : opérations en attente, refusées (avec le motif) et « Réessayer ».
class SyncScreen extends ConsumerWidget {
  const SyncScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final status = ref.watch(syncStatusProvider);
    final ops = ref.watch(pendingOperationsProvider).value ?? const <PendingOperation>[];
    final queue = ref.read(queueProvider);
    return Scaffold(
      appBar: AppBar(title: Text(l10n.syncTitle)),
      body: ListView(
        padding: const EdgeInsets.only(bottom: 32),
        children: [
          const ClockWarningBanner(),
          Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                const Align(alignment: AlignmentDirectional.centerStart, child: SyncIndicator()),
                const SizedBox(height: 12),
                Text(
                  status.lastSyncAt == null ? l10n.neverSynced : l10n.lastSync(formatDateTime(status.lastSyncAt)),
                  style: Theme.of(context).textTheme.titleMedium,
                ),
                if (status.lastError != null) ...[
                  const SizedBox(height: 4),
                  Text(l10n.errorMessage(status.lastError!), style: TextStyle(color: AppTheme.danger(context))),
                ],
                const SizedBox(height: 16),
                FilledButton.icon(
                  key: const Key('sync-now'),
                  onPressed: status.running ? null : () => runSync(context, ref),
                  icon: const Icon(Icons.sync),
                  label: Text(status.running ? l10n.syncRunning : l10n.syncNow),
                ),
              ],
            ),
          ),
          SectionTitle(
            l10n.pendingOperations,
            trailing: status.failed > 0
                ? TextButton(
                    key: const Key('retry-all'),
                    onPressed: () async {
                      await queue.retryAll();
                      if (context.mounted) await runSync(context, ref);
                    },
                    child: Text(l10n.retryAll),
                  )
                : null,
          ),
          if (ops.isEmpty) EmptyState(l10n.noPendingOperations, icon: Icons.cloud_done),
          for (final op in ops) _OperationTile(op),
        ],
      ),
    );
  }
}

class _OperationTile extends ConsumerWidget {
  const _OperationTile(this.op);

  final PendingOperation op;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final failed = op.state == OperationState.failed;
    return Card(
      margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Icon(failed ? Icons.error : Icons.schedule_send,
                    color: failed ? AppTheme.danger(context) : AppTheme.warning(context)),
                const SizedBox(width: 8),
                Expanded(child: Text(l10n.operationType(op.type), style: Theme.of(context).textTheme.titleMedium)),
                Ltr(formatDateTime(op.createdAt)),
              ],
            ),
            if (failed) ...[
              const SizedBox(height: 6),
              Text(
                '${l10n.operationFailed} : ${l10n.errorMessage(op.lastErrorCode ?? '')}',
                style: TextStyle(color: AppTheme.danger(context), fontWeight: FontWeight.w600),
              ),
              if (op.lastError != null) Text(op.lastError!),
              Align(
                alignment: AlignmentDirectional.centerEnd,
                child: OutlinedButton.icon(
                  onPressed: () async {
                    await ref.read(queueProvider).retry(op.seq);
                    if (context.mounted) await runSync(context, ref);
                  },
                  icon: const Icon(Icons.refresh),
                  label: Text(l10n.retry),
                ),
              ),
            ] else if (op.attempts > 0)
              Text(l10n.attempts(op.attempts)),
          ],
        ),
      ),
    );
  }
}
