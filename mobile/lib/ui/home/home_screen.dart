import 'package:flutter/material.dart' hide Badge;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/providers.dart';
import '../../app/router.dart';
import '../../data/local/database.dart';
import '../../data/repositories/work_order_repository.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import '../sync/sync_feedback.dart';

/// « Mes OT du jour » : triés par priorité puis date, avec l'indicateur de synchro.
class HomeScreen extends ConsumerWidget {
  const HomeScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final orders = ref.watch(myWorkOrdersProvider);
    final now = ref.watch(nowProvider)();
    return Scaffold(
      appBar: AppBar(
        title: Text(l10n.myWorkOrders),
        actions: [
          const Padding(padding: EdgeInsetsDirectional.only(end: 4), child: SyncIndicator()),
          IconButton(
            key: const Key('open-settings'),
            tooltip: l10n.settings,
            icon: const Icon(Icons.settings),
            onPressed: () => context.push(Routes.settings),
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        key: const Key('open-scan'),
        onPressed: () => context.push(Routes.scan),
        icon: const Icon(Icons.qr_code_scanner, size: 32),
        label: Text(l10n.scan, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w700)),
      ),
      body: Column(
        children: [
          const ClockWarningBanner(),
          Expanded(
            child: RefreshIndicator(
              onRefresh: () => runSync(context, ref),
              child: switch (orders) {
                AsyncData(:final value) => _WorkOrderList(groupMyWorkOrders(value, now), now),
                AsyncError() => ListView(children: [EmptyState(l10n.errorGeneric('DB'))]),
                _ => const Center(child: CircularProgressIndicator()),
              },
            ),
          ),
        ],
      ),
    );
  }
}

class _WorkOrderList extends StatelessWidget {
  const _WorkOrderList(this.orders, this.now);

  final MyWorkOrders orders;
  final DateTime now;

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    if (orders.isEmpty) {
      return ListView(children: [EmptyState(l10n.noWorkOrders, icon: Icons.task_alt)]);
    }
    return ListView(
      padding: const EdgeInsets.only(bottom: 120),
      children: [
        SectionTitle(l10n.sectionToday, trailing: Ltr('${orders.today.length}')),
        if (orders.today.isEmpty) EmptyState(l10n.nothingToday, icon: Icons.task_alt),
        for (final wo in orders.today) WorkOrderCard(wo, now: now),
        if (orders.upcoming.isNotEmpty) ...[
          SectionTitle(l10n.sectionUpcoming, trailing: Ltr('${orders.upcoming.length}')),
          for (final wo in orders.upcoming) WorkOrderCard(wo, now: now),
        ],
        if (orders.done.isNotEmpty) ...[
          SectionTitle(l10n.sectionDone, trailing: Ltr('${orders.done.length}')),
          for (final wo in orders.done) WorkOrderCard(wo, now: now),
        ],
      ],
    );
  }
}

class WorkOrderCard extends StatelessWidget {
  const WorkOrderCard(this.wo, {super.key, required this.now});

  final WorkOrder wo;
  final DateTime now;

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final theme = Theme.of(context);
    final late = wo.plannedStart != null && wo.plannedStart!.isBefore(now) && (wo.status == 'NEW' || wo.status == 'PLANNED');
    return Card(
      margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
      child: InkWell(
        key: Key('work-order-${wo.number}'),
        borderRadius: BorderRadius.circular(12),
        onTap: () => context.push(Routes.workOrder(wo.id)),
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: AppTheme.minTouch),
          child: Padding(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Ltr(wo.number, style: theme.textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700)),
                    const Spacer(),
                    if (wo.plannedStart != null)
                      Row(
                        children: [
                          Icon(Icons.schedule, size: 20, color: late ? AppTheme.danger(context) : null),
                          const SizedBox(width: 4),
                          Ltr(plannedLabel(wo.plannedStart, now),
                              style: TextStyle(
                                fontSize: 16,
                                fontWeight: FontWeight.w600,
                                color: late ? AppTheme.danger(context) : null,
                              )),
                        ],
                      ),
                  ],
                ),
                const SizedBox(height: 6),
                Text(wo.title, style: theme.textTheme.titleLarge),
                const SizedBox(height: 4),
                Row(
                  children: [
                    const Icon(Icons.precision_manufacturing_outlined, size: 20),
                    const SizedBox(width: 6),
                    Ltr(wo.equipmentCode, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 16)),
                    const SizedBox(width: 6),
                    Expanded(child: Text(wo.equipmentName, maxLines: 1, overflow: TextOverflow.ellipsis)),
                  ],
                ),
                const SizedBox(height: 10),
                Wrap(
                  spacing: 8,
                  runSpacing: 6,
                  children: [
                    WorkOrderStatusBadge(wo.status),
                    PriorityBadge(wo.priority),
                    TypeBadge(wo.type),
                    if (wo.lotoRequired && !wo.lotoCompleted)
                      Badge(l10n.lockoutRequired, tone: BadgeTone.danger, icon: Icons.lock_outline),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
