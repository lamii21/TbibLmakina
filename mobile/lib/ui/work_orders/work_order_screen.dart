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
