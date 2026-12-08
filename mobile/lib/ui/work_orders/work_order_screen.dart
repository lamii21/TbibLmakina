import 'package:flutter/material.dart' hide Badge;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/providers.dart';
import '../../app/router.dart';
import '../../core/time.dart';
import '../../data/local/database.dart';
import '../../data/repositories/work_order_repository.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';

/// Fiche OT (lecture). L'exécution (transitions, consignation, temps, pièces, rapport) arrive en phase 6b.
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
    final tasks = ref.watch(workOrderTasksProvider(wo.id)).value ?? const <WorkOrderTask>[];
    final lockout = ref.watch(workOrderLockoutProvider(wo.id)).value ?? const <LockoutStep>[];
    final labor = ref.watch(workOrderLaborProvider(wo.id)).value ?? const <LaborEntry>[];
    final parts = ref.watch(workOrderPartsProvider(wo.id)).value ?? const <WorkOrderPart>[];
    final codes = {for (final c in ref.watch(failureCodesProvider).value ?? const <FailureCode>[]) c.id: c};
    String codeLabel(String? id) {
      final code = codes[id];
      if (code == null) return '';
      final label = context.isArabic ? (code.labelAr ?? code.labelFr) : code.labelFr;
      return '${code.code} · $label';
    }

    final assignees = WorkOrderRepository.assigneeNames(wo);
    return ListView(
      padding: const EdgeInsets.only(bottom: 32),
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
        if (wo.lotoRequired) ...[
          SectionTitle(l10n.lockout,
              trailing: Badge(wo.lotoCompleted ? l10n.lockoutDone : l10n.lockoutRequired,
                  tone: wo.lotoCompleted ? BadgeTone.success : BadgeTone.danger, icon: Icons.lock_outline)),
          for (final step in lockout)
            CheckboxListTile(
              value: step.checked,
              onChanged: null,
              title: Text(context.isArabic ? (step.labelAr ?? step.labelFr) : step.labelFr),
              subtitle: step.checkedAt == null ? null : Ltr(formatDateTime(step.checkedAt)),
            ),
        ],
        if (tasks.isNotEmpty) ...[
          SectionTitle(l10n.routine, trailing: Ltr('${wo.tasksDone}/${wo.tasksTotal}')),
          for (final (index, task) in tasks.indexed)
            ListTile(
              leading: CircleAvatar(child: Ltr('${index + 1}')),
              title: Text(task.label),
              subtitle: task.type == 'MEASURE'
                  ? Ltr([
                      if (task.minValue != null || task.maxValue != null)
                        '[${formatNumber(task.minValue)} – ${formatNumber(task.maxValue)}] ${task.unit ?? ''}',
                      if (task.measuredValue != null) '= ${formatNumber(task.measuredValue)} ${task.unit ?? ''}',
                    ].join('  '))
                  : null,
              trailing: Icon(
                task.done ? (task.outOfRange ? Icons.warning : Icons.check_circle) : Icons.radio_button_unchecked,
                color: task.done ? (task.outOfRange ? AppTheme.warning(context) : AppTheme.ok(context)) : null,
                size: 32,
              ),
            ),
        ],
        if (labor.isNotEmpty) ...[
          SectionTitle(l10n.labor),
          for (final entry in labor)
            ListTile(
              leading: const Icon(Icons.timer_outlined),
              title: Text(entry.technicianName ?? ''),
              subtitle: Ltr('${formatDateTime(entry.startedAt)} → ${formatTime(entry.finishedAt)}'),
              trailing: entry.finishedAt == null
                  ? null
                  : Text(l10n.minutes(entry.finishedAt!.difference(entry.startedAt).inMinutes)),
            ),
        ],
        if (parts.isNotEmpty) ...[
          SectionTitle(l10n.parts),
          for (final p in parts)
            ListTile(
              leading: const Icon(Icons.inventory_2_outlined),
              title: Text(p.part.name),
              subtitle: Ltr(p.part.reference),
              trailing: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(l10n.issued('${formatNumber(p.line.quantityIssued)} ${p.part.unit}'),
                      style: const TextStyle(fontWeight: FontWeight.w700)),
                  if (p.line.quantityReserved > 0)
                    Text(l10n.reserved('${formatNumber(p.line.quantityReserved)} ${p.part.unit}')),
                ],
              ),
            ),
        ],
        if (wo.symptomCodeId != null || wo.causeCodeId != null || wo.remedyCodeId != null ||
            (wo.actionReport?.isNotEmpty ?? false)) ...[
          SectionTitle(l10n.report),
          if (wo.symptomCodeId != null) InfoRow(l10n.symptom, Text(codeLabel(wo.symptomCodeId))),
          if (wo.causeCodeId != null) InfoRow(l10n.cause, Text(codeLabel(wo.causeCodeId))),
          if (wo.remedyCodeId != null) InfoRow(l10n.remedy, Text(codeLabel(wo.remedyCodeId))),
          if (wo.actionReport?.isNotEmpty ?? false)
            Padding(padding: const EdgeInsets.all(16), child: Text(wo.actionReport!)),
        ],
      ],
    );
  }
}
