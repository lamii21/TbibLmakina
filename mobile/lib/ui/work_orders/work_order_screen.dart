import 'package:flutter/material.dart' hide Badge;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/providers.dart';
import '../../app/router.dart';
import '../../core/time.dart';
import '../../core/work_order_state_machine.dart';
import '../../data/local/database.dart';
import '../../data/repositories/work_order_repository.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import 'sections.dart';
import 'transition_bar.dart';

/// Fiche OT et son exécution sur le téléphone (EF-41, EF-42) : consignation, chronomètre, gamme, pièces,
/// rapport, photos et signature, transitions. Tout est écrit dans la base locale et la file.
class WorkOrderScreen extends ConsumerWidget {
  const WorkOrderScreen({super.key, required this.workOrderId});

  final String workOrderId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final wo = ref.watch(workOrderProvider(workOrderId));
    return Scaffold(
      appBar: AppBar(
        title: switch (wo) {
          AsyncData(value: final w?) => Ltr(w.number),
          _ => Text(l10n.workOrderTitle),
        },
      ),
      body: switch (wo) {
        AsyncData(value: final w?) => _WorkOrderBody(w),
        AsyncData() => EmptyState(l10n.notFound, icon: Icons.search_off),
        AsyncError() => EmptyState(l10n.errorGeneric('DB')),
        _ => const Center(child: CircularProgressIndicator()),
      },
      bottomNavigationBar: TransitionBar(workOrderId),
    );
  }
}

class _WorkOrderBody extends ConsumerWidget {
  const _WorkOrderBody(this.wo);

  final WorkOrder wo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final theme = Theme.of(context);
    final view = ref.watch(executionViewProvider(wo.id));
    final assignees = WorkOrderRepository.assigneeNames(wo);
    return ListView(
      key: const Key('work-order-list'),
      padding: const EdgeInsets.only(bottom: 24),
      children: [
        Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(wo.title, style: theme.textTheme.headlineSmall),
              const SizedBox(height: 10),
              Wrap(
                spacing: 8,
                runSpacing: 6,
                children: [WorkOrderStatusBadge(wo.status), PriorityBadge(wo.priority), TypeBadge(wo.type)],
              ),
            ],
          ),
        ),
        _SyncBanners(wo),
        Card(
          margin: const EdgeInsets.symmetric(horizontal: 12),
          child: ListTile(
            key: const Key('open-equipment'),
            minTileHeight: AppTheme.minTouch,
            leading: const Icon(Icons.precision_manufacturing_outlined, size: 32),
            title: Ltr(wo.equipmentCode, style: const TextStyle(fontWeight: FontWeight.w700)),
            subtitle: Text([wo.equipmentName, ?wo.areaName].join(' · ')),
            trailing: const Icon(Icons.chevron_right),
            onTap: () => context.push(Routes.equipment(wo.equipmentId)),
          ),
        ),
        const SizedBox(height: 8),
        if (wo.plannedStart != null) InfoRow(l10n.plannedStart, Ltr(formatDateTime(wo.plannedStart))),
        if (wo.dueAt != null) InfoRow(l10n.dueAt, Ltr(formatDateTime(wo.dueAt))),
        if (wo.estimatedMinutes != null) InfoRow(l10n.estimated, Text(l10n.minutes(wo.estimatedMinutes!))),
        if (assignees.isNotEmpty) InfoRow(l10n.assignees, Text(assignees.join(', '))),
        if (wo.workRequestNumber != null) InfoRow(l10n.workRequest, Ltr(wo.workRequestNumber!)),
        if (wo.preventivePlanName != null) InfoRow(l10n.preventivePlan, Text(wo.preventivePlanName!)),
        if (wo.downtimeStart != null)
          InfoRow(
            l10n.downtime,
            Text(
              wo.downtimeEnd == null
                  ? l10n.downtimeSince(formatDateTime(wo.downtimeStart))
                  : '${formatDateTime(wo.downtimeStart)} → ${formatDateTime(wo.downtimeEnd)}',
              style: wo.downtimeEnd == null ? TextStyle(color: AppTheme.danger(context), fontWeight: FontWeight.w700) : null,
            ),
          ),
        if (wo.description != null && wo.description!.isNotEmpty) ...[
          SectionTitle(l10n.description),
          Padding(padding: const EdgeInsets.symmetric(horizontal: 16), child: Text(wo.description!)),
        ],
        if (wo.lotoRequired) LockoutSection(wo),
        RoutineSection(wo),
        if (WorkOrderStatus.reportable.contains(wo.status)) LaborSection(wo, running: view?.runningTimer),
        PartsSection(wo),
        if (WorkOrderStatus.reportable.contains(wo.status)) ReportSection(wo, key: ValueKey('report-${wo.id}')),
        PhotosSection(wo),
      ],
    );
  }
}

/// Bandeaux de synchronisation (ADR 0015) : technicien retiré de l'OT avec des saisies non envoyées, et
/// conflits qui attendent la décision du responsable.
class _SyncBanners extends ConsumerWidget {
  const _SyncBanners(this.wo);

  final WorkOrder wo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final conflicts = ref.watch(openConflictsProvider(wo.id)).value ?? const [];
    return Column(
      children: [
        if (wo.removedAt != null)
          _Banner(
            key: const Key('removed-banner'),
            color: AppTheme.danger(context),
            foreground: Colors.white,
            icon: Icons.person_remove_outlined,
            text: l10n.removedFromWorkOrder,
          ),
        if (conflicts.isNotEmpty)
          _Banner(
            key: const Key('conflict-banner'),
            color: AppTheme.warning(context),
            foreground: Colors.black,
            icon: Icons.call_split,
            text: l10n.conflictPending(conflicts.length),
          ),
      ],
    );
  }
}

class _Banner extends StatelessWidget {
  const _Banner({super.key, required this.color, required this.foreground, required this.icon, required this.text});

  final Color color;
  final Color foreground;
  final IconData icon;
  final String text;

  @override
  Widget build(BuildContext context) => Container(
    width: double.infinity,
    margin: const EdgeInsets.fromLTRB(12, 0, 12, 8),
    padding: const EdgeInsets.all(12),
    decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(8)),
    child: Row(
      children: [
        Icon(icon, color: foreground, size: 28),
        const SizedBox(width: 12),
        Expanded(child: Text(text, style: TextStyle(color: foreground, fontWeight: FontWeight.w600))),
      ],
    ),
  );
}
