import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/providers.dart';
import '../../core/work_order_state_machine.dart';
import '../../theme.dart';
import '../common/labels.dart';
import 'actions.dart';

/// Boutons de changement de statut du technicien (copie restreinte, ADR 0014 §6). Un bouton dont les
/// conditions ne sont pas remplies est désactivé, avec la liste de ce qui manque au-dessus.
class TransitionBar extends ConsumerWidget {
  const TransitionBar(this.workOrderId, {super.key});

  final String workOrderId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final view = ref.watch(executionViewProvider(workOrderId));
    if (view == null || view.transitions.isEmpty) return const SizedBox.shrink();
    final l10n = context.l10n;
    final wo = view.wo;
    final blocked = [
      for (final to in view.transitions)
        if (view.missing[to]!.isNotEmpty) (to, view.missing[to]!),
    ];
    return Material(
      elevation: 8,
      color: Theme.of(context).colorScheme.surface,
      child: SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(12, 8, 12, 8),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              for (final (to, missing) in blocked)
                Container(
                  key: Key('missing-$to'),
                  margin: const EdgeInsets.only(bottom: 8),
                  padding: const EdgeInsets.all(10),
                  decoration: BoxDecoration(
                    border: Border.all(color: AppTheme.warning(context), width: 2),
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(to == WorkOrderStatus.done ? l10n.missingToFinish : l10n.missingToStart,
                          style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 16)),
                      for (final p in missing) Text('• ${l10n.precondition(p)}', style: const TextStyle(fontSize: 16)),
                    ],
                  ),
                ),
              Row(
                children: [
                  for (final (i, to) in view.transitions.indexed) ...[
                    if (i > 0) const SizedBox(width: 12),
                    Expanded(
                      child: _button(context, ref, wo.status, to, enabled: view.missing[to]!.isEmpty),
                    ),
                  ],
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _button(BuildContext context, WidgetRef ref, String from, String to, {required bool enabled}) {
    final l10n = context.l10n;
    final label = Text(l10n.transitionAction(from, to), textAlign: TextAlign.center);
    Future<void> go() async {
      if (to == WorkOrderStatus.done) {
        final ok = await showDialog<bool>(
          context: context,
          builder: (context) => AlertDialog(
            title: Text(l10n.confirmDoneTitle),
            content: Text(l10n.confirmDone),
            actions: [
              TextButton(onPressed: () => Navigator.pop(context, false), child: Text(l10n.cancel)),
              FilledButton(key: const Key('confirm-done'), onPressed: () => Navigator.pop(context, true),
                  child: Text(l10n.confirm)),
            ],
          ),
        );
        if (ok != true || !context.mounted) return;
      }
      await runAction(context, ref, () => ref.read(executionRepositoryProvider).transition(workOrderId, to),
          success: l10n.statusSaved(l10n.workOrderStatus(to)));
    }

    final key = Key('transition-$to');
    if (to == WorkOrderStatus.waitingParts) {
      return OutlinedButton(key: key, onPressed: enabled ? go : null, child: label);
    }
    return FilledButton(
      key: key,
      style: to == WorkOrderStatus.done
          ? FilledButton.styleFrom(backgroundColor: AppTheme.ok(context), foregroundColor: Colors.white)
          : null,
      onPressed: enabled ? go : null,
      child: label,
    );
  }
}
