import 'dart:async';

import 'package:flutter/material.dart' hide Badge;
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/providers.dart';
import '../../core/time.dart';
import '../../core/work_order_state_machine.dart';
import '../../data/local/database.dart';
import '../../data/repositories/auth_repository.dart';
import '../../data/repositories/execution_repository.dart';
import '../../data/repositories/work_order_repository.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import 'actions.dart';
import 'dialogs.dart';
import 'signature_screen.dart';

/// Pastille « en attente d'envoi » d'une saisie locale.
class PendingMark extends StatelessWidget {
  const PendingMark({super.key});

  @override
  Widget build(BuildContext context) => Tooltip(
    message: context.l10n.pendingSend,
    child: Icon(Icons.cloud_upload_outlined, color: AppTheme.warning(context)),
  );
}

// ---- Consignation (EI-07) ----

class LockoutSection extends ConsumerWidget {
  const LockoutSection(this.wo, {super.key});

  final WorkOrder wo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final steps = ref.watch(workOrderLockoutProvider(wo.id)).value ?? const <LockoutStep>[];
    final attachments = ref.watch(workOrderAttachmentsProvider(wo.id)).value ?? const <Attachment>[];
    final proof = attachments.any((a) => a.kind == AttachmentKind.lotoProof);
    final editable = WorkOrderStatus.beforeStart.contains(wo.status) && !wo.lotoCompleted;
    final repo = ref.read(executionRepositoryProvider);
    final unchecked = steps.where((s) => !s.checked).length;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        SectionTitle(l10n.lockout,
            trailing: Badge(wo.lotoCompleted ? l10n.lockoutDone : l10n.lockoutRequired,
                tone: wo.lotoCompleted ? BadgeTone.success : BadgeTone.danger, icon: Icons.lock_outline)),
        if (editable) Padding(padding: const EdgeInsets.symmetric(horizontal: 16), child: Text(l10n.lockoutHint)),
        for (final step in steps)
          CheckboxListTile(
            key: Key('lockout-step-${step.position}'),
            value: step.checked,
            onChanged: editable
                ? (v) => runAction(context, ref, () => repo.setLockoutStep(wo.id, step.id, v ?? false))
                : null,
            title: Text(context.isArabic ? (step.labelAr ?? step.labelFr) : step.labelFr),
            subtitle: step.checkedAt == null ? null : Ltr(formatDateTime(step.checkedAt)),
          ),
        if (editable) ...[
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 0),
            child: OutlinedButton.icon(
              key: const Key('lockout-proof'),
              onPressed: () async {
                final path = await takePhoto(context, ref);
                if (path == null || !context.mounted) return;
                await runAction(context, ref, () => repo.addWorkOrderPhoto(wo.id, AttachmentKind.lotoProof, path),
                    success: l10n.photoSaved);
              },
              icon: Icon(proof ? Icons.check_circle : Icons.photo_camera, color: proof ? AppTheme.ok(context) : null),
              label: Text(proof ? l10n.lockoutProofTaken : l10n.lockoutProof),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 0),
            child: FilledButton.icon(
              key: const Key('lockout-validate'),
              onPressed: unchecked == 0 && proof
                  ? () => runAction(context, ref, () => repo.completeLockout(wo.id), success: l10n.lockoutValidated)
                  : null,
              icon: const Icon(Icons.lock),
              label: Text(l10n.lockoutValidate),
            ),
          ),
          if (unchecked > 0 || !proof)
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 6, 16, 0),
              child: Text(
                [if (unchecked > 0) l10n.lockoutUnchecked(unchecked), if (!proof) l10n.lockoutNoProof].join(' · '),
                style: TextStyle(color: AppTheme.danger(context), fontWeight: FontWeight.w600),
              ),
            ),
        ],
      ],
    );
  }
}

// ---- Temps passés et chronomètre ----

class LaborSection extends ConsumerStatefulWidget {
  const LaborSection(this.wo, {super.key, this.running});

  final WorkOrder wo;
  final LaborEntry? running;

  @override
  ConsumerState<LaborSection> createState() => _LaborSectionState();
}

class _LaborSectionState extends ConsumerState<LaborSection> {
  Timer? _ticker;

  @override
  void initState() {
    super.initState();
    _syncTicker();
  }

  @override
  void didUpdateWidget(LaborSection oldWidget) {
    super.didUpdateWidget(oldWidget);
    _syncTicker();
  }

  void _syncTicker() {
    if (widget.running != null) {
      _ticker ??= Timer.periodic(const Duration(seconds: 1), (_) => setState(() {}));
    } else {
      _ticker?.cancel();
      _ticker = null;
    }
  }

  @override
  void dispose() {
    _ticker?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final wo = widget.wo;
    final running = widget.running;
    final labor = ref.watch(workOrderLaborProvider(wo.id)).value ?? const <LaborEntry>[];
    final repo = ref.read(executionRepositoryProvider);
    final me = ref.watch(currentUserProvider);
    final now = ref.read(nowProvider)().toUtc();
    final canStart = wo.status == WorkOrderStatus.inProgress && me != null;
    final canAdd = WorkOrderStatus.reportable.contains(wo.status) && me != null;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        SectionTitle(l10n.labor),
        if (running != null)
          Card(
            margin: const EdgeInsets.symmetric(horizontal: 12),
            color: Theme.of(context).colorScheme.primaryContainer,
            child: Padding(
              padding: const EdgeInsets.all(12),
              child: Row(
                children: [
                  const Icon(Icons.timer, size: 36),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Ltr(formatElapsed(now.difference(running.startedAt)),
                        style: const TextStyle(fontSize: 32, fontWeight: FontWeight.w800)),
                  ),
                  FilledButton.icon(
                    key: const Key('timer-stop'),
                    style: FilledButton.styleFrom(backgroundColor: AppTheme.danger(context)),
                    onPressed: () => runAction(context, ref, () => repo.stopTimer(running.id), success: l10n.savedOffline),
                    icon: const Icon(Icons.stop),
                    label: Text(l10n.timerStop),
                  ),
                ],
              ),
            ),
          )
        else if (canStart)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: FilledButton.icon(
              key: const Key('timer-start'),
              onPressed: () => runAction(context, ref, () => repo.startTimer(wo.id, me)),
              icon: const Icon(Icons.play_arrow),
              label: Text(l10n.timerStart),
            ),
          ),
        for (final entry in labor.where((l) => l.finishedAt != null))
          ListTile(
            leading: const Icon(Icons.timer_outlined),
            title: Text(entry.technicianName ?? ''),
            subtitle: Ltr('${formatDateTime(entry.startedAt)} → ${formatTime(entry.finishedAt)}'),
            trailing: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(l10n.minutes(entry.finishedAt!.difference(entry.startedAt).inMinutes)),
                if (entry.pending) ...[const SizedBox(width: 8), const PendingMark()],
              ],
            ),
          ),
        if (canAdd)
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 0),
            child: OutlinedButton.icon(
              key: const Key('labor-add'),
              onPressed: () async {
                final range = await showDialog<LaborRange>(context: context, builder: (_) => LaborDialog(now: now));
                if (range == null || !context.mounted) return;
                await runAction(context, ref, () => repo.addLabor(wo.id, me, range.start, range.end),
                    success: l10n.savedOffline);
              },
              icon: const Icon(Icons.more_time),
              label: Text(l10n.addLabor),
            ),
          ),
      ],
    );
  }
}

// ---- Gamme opératoire (EF-23) ----

class RoutineSection extends ConsumerWidget {
  const RoutineSection(this.wo, {super.key});

  final WorkOrder wo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final tasks = ref.watch(workOrderTasksProvider(wo.id)).value ?? const <WorkOrderTask>[];
    if (tasks.isEmpty) return const SizedBox.shrink();
    final editable = WorkOrderStatus.working.contains(wo.status);
    final repo = ref.read(executionRepositoryProvider);
    final done = tasks.where((t) => t.done).length;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        SectionTitle(l10n.routine, trailing: Ltr('$done/${tasks.length}')),
        if (!editable && wo.status != WorkOrderStatus.done)
          Padding(padding: const EdgeInsets.symmetric(horizontal: 16), child: Text(l10n.routineLocked)),
        for (final (index, task) in tasks.indexed)
          switch (task.type) {
            'CHECK' => CheckboxListTile(
              key: Key('task-${index + 1}'),
              value: task.done,
              secondary: CircleAvatar(child: Ltr('${index + 1}')),
              title: Text(task.label),
              onChanged: editable ? (v) => runAction(context, ref, () => repo.checkTask(task.id, v ?? false)) : null,
            ),
            'MEASURE' => ListTile(
              key: Key('task-${index + 1}'),
              minTileHeight: AppTheme.minTouch,
              leading: CircleAvatar(child: Ltr('${index + 1}')),
              title: Text(task.label),
              subtitle: Wrap(
                spacing: 8,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  if (task.minValue != null || task.maxValue != null)
                    Ltr('[${formatNumber(task.minValue)} – ${formatNumber(task.maxValue)}] ${task.unit ?? ''}'),
                  if (task.measuredValue != null)
                    Ltr('= ${formatNumber(task.measuredValue)} ${task.unit ?? ''}',
                        style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 18)),
                  if (task.outOfRange) Badge(l10n.outOfRange, tone: BadgeTone.warning, icon: Icons.warning),
                ],
              ),
              trailing: _TaskIcon(task),
              onTap: editable
                  ? () async {
                      final measure = await showDialog<Measure>(context: context, builder: (_) => MeasureDialog(task));
                      if (measure == null || !context.mounted) return;
                      await runAction(context, ref,
                          () => repo.measureTask(task.id, measure.value, comment: measure.comment));
                    }
                  : null,
            ),
            _ => ListTile(
              key: Key('task-${index + 1}'),
              minTileHeight: AppTheme.minTouch,
              leading: CircleAvatar(child: Ltr('${index + 1}')),
              title: Text(task.label),
              subtitle: Text(task.done ? l10n.photoTaken : l10n.takePhoto),
              trailing: task.done ? _TaskIcon(task) : const Icon(Icons.photo_camera, size: 32),
              onTap: editable && !task.done
                  ? () async {
                      final path = await takePhoto(context, ref);
                      if (path == null || !context.mounted) return;
                      await runAction(context, ref, () => repo.addTaskPhoto(task.id, path), success: l10n.photoSaved);
                    }
                  : null,
            ),
          },
      ],
    );
  }
}

class _TaskIcon extends StatelessWidget {
  const _TaskIcon(this.task);

  final WorkOrderTask task;

  @override
  Widget build(BuildContext context) => Icon(
    task.done ? (task.outOfRange ? Icons.warning : Icons.check_circle) : Icons.radio_button_unchecked,
    color: task.done ? (task.outOfRange ? AppTheme.warning(context) : AppTheme.ok(context)) : null,
    size: 32,
  );
}

// ---- Pièces (EF-31 ; mouvements, jamais une quantité de stock) ----

class PartsSection extends ConsumerWidget {
  const PartsSection(this.wo, {super.key});

  final WorkOrder wo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final lines = ref.watch(workOrderPartsProvider(wo.id)).value ?? const <WorkOrderPart>[];
    final movements = ref.watch(workOrderMovementsProvider(wo.id)).value ?? const <StockMovement>[];
    final compatible = ref.watch(equipmentPartsProvider(wo.equipmentId)).value ?? const <Part>[];
    final canIssue = (ref.watch(currentUserProvider)?.can('STOCK_ISSUE') ?? false);
    final repo = ref.read(executionRepositoryProvider);
    final parts = {for (final l in lines) l.part.id: l.part, for (final p in compatible) p.id: p};
    final pendingParts = {for (final m in movements) m.partId};
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        SectionTitle(l10n.parts),
        if (lines.isEmpty) Padding(padding: const EdgeInsets.symmetric(horizontal: 16), child: Text(l10n.noPartsYet)),
        for (final p in lines)
          ListTile(
            leading: const Icon(Icons.inventory_2_outlined),
            title: Text(p.part.name),
            subtitle: Ltr([
              p.part.reference,
              l10n.issued('${formatNumber(p.line.quantityIssued)} ${p.part.unit}'),
              if (p.line.quantityReserved > 0) l10n.reserved('${formatNumber(p.line.quantityReserved)} ${p.part.unit}'),
            ].join(' · ')),
            trailing: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                if (pendingParts.contains(p.part.id)) const PendingMark(),
                if (canIssue && p.line.quantityIssued > 0 && WorkOrderStatus.partReturn.contains(wo.status))
                  TextButton(
                    key: Key('return-${p.part.reference}'),
                    onPressed: () async {
                      final q = await showDialog<double>(context: context,
                          builder: (_) => QuantityDialog(title: '${l10n.returnPart} · ${p.part.name}', max: p.line.quantityIssued));
                      if (q == null || !context.mounted) return;
                      await runAction(context, ref, () => repo.returnPart(wo.id, p.part.id, q), success: l10n.savedOffline);
                    },
                    child: Text(l10n.returnPart),
                  ),
              ],
            ),
          ),
        if (canIssue && WorkOrderStatus.partIssue.contains(wo.status))
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 0),
            child: OutlinedButton.icon(
              key: const Key('issue-part'),
              onPressed: () async {
                if (parts.isEmpty) {
                  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(l10n.noPartToIssue)));
                  return;
                }
                final issue = await showDialog<PartIssue>(context: context,
                    builder: (_) => IssuePartDialog(parts.values.toList()..sort((a, b) => a.reference.compareTo(b.reference))));
                if (issue == null || !context.mounted) return;
                await runAction(context, ref, () => repo.issuePart(wo.id, issue.part.id, issue.quantity),
                    success: l10n.savedOffline);
              },
              icon: const Icon(Icons.outbox),
              label: Text(l10n.issuePart),
            ),
          ),
      ],
    );
  }
}

// ---- Rapport et remise en marche (EF-15, EF-16, ADR 0009) ----

class ReportSection extends ConsumerStatefulWidget {
  const ReportSection(this.wo, {super.key});

  final WorkOrder wo;

  @override
  ConsumerState<ReportSection> createState() => _ReportSectionState();
}

class _ReportSectionState extends ConsumerState<ReportSection> {
  late final _text = TextEditingController(text: widget.wo.actionReport ?? '');
  late String? _symptom = widget.wo.symptomCodeId;
  late String? _cause = widget.wo.causeCodeId;
  late String? _remedy = widget.wo.remedyCodeId;

  @override
  void dispose() {
    _text.dispose();
    super.dispose();
  }

  Widget _codeField(String type, String label, String? value, ValueChanged<String?> onChanged,
      List<FailureCode> codes, String? family) {
    final l10n = context.l10n;
    final options = codes.where((c) => c.type == type && (c.equipmentFamily == null || c.equipmentFamily == family))
        .toList()
      ..sort((a, b) => a.code.compareTo(b.code));
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 0),
      child: DropdownButtonFormField<String?>(
        key: Key('report-$type'),
        initialValue: options.any((c) => c.id == value) ? value : null,
        isExpanded: true,
        itemHeight: AppTheme.minTouch,
        decoration: InputDecoration(labelText: label),
        items: [
          DropdownMenuItem<String?>(value: null, child: Text(l10n.noCode)),
          for (final c in options)
            DropdownMenuItem<String?>(
              value: c.id,
              child: Text('${c.code} · ${context.isArabic ? (c.labelAr ?? c.labelFr) : c.labelFr}',
                  overflow: TextOverflow.ellipsis),
            ),
        ],
        onChanged: onChanged,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final wo = widget.wo;
    final codes = ref.watch(failureCodesProvider).value ?? const <FailureCode>[];
    final family = ref.watch(equipmentProvider(wo.equipmentId)).value?.family;
    final repo = ref.read(executionRepositoryProvider);
    final downtimeOpen = wo.downtimeStart != null && wo.downtimeEnd == null;
    final restartEditable = downtimeOpen && wo.status != WorkOrderStatus.done;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        SectionTitle(l10n.report),
        _codeField('SYMPTOM', l10n.symptom, _symptom, (v) => setState(() => _symptom = v), codes, family),
        _codeField('CAUSE', l10n.cause, _cause, (v) => setState(() => _cause = v), codes, family),
        _codeField('REMEDY', l10n.remedy, _remedy, (v) => setState(() => _remedy = v), codes, family),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 0),
          child: TextField(
            key: const Key('report-text'),
            controller: _text,
            minLines: 3,
            maxLines: 8,
            maxLength: 10000,
            decoration: InputDecoration(labelText: l10n.actionReport, alignLabelWithHint: true),
          ),
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: FilledButton.icon(
            key: const Key('report-save'),
            onPressed: () async {
              FocusScope.of(context).unfocus();
              await runAction(context, ref, () => repo.saveReport(wo.id, symptomCodeId: _symptom, causeCodeId: _cause,
                  remedyCodeId: _remedy, actionReport: _text.text), success: l10n.reportSaved);
            },
            icon: const Icon(Icons.save),
            label: Text(l10n.saveReport),
          ),
        ),
        if (restartEditable) ...[
          SectionTitle(l10n.restartTime),
          InfoRow(l10n.downtime, Ltr(formatDateTime(wo.downtimeStart))),
          InfoRow(
            l10n.restartTime,
            wo.machineRestartedAt == null
                ? Text(l10n.restartMissing, style: TextStyle(color: AppTheme.danger(context), fontWeight: FontWeight.w700))
                : Ltr(formatDateTime(wo.machineRestartedAt),
                    key: const Key('restart-value'), style: const TextStyle(fontWeight: FontWeight.w700)),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: Row(
              children: [
                Expanded(
                  child: FilledButton.tonal(
                    key: const Key('restart-now'),
                    onPressed: () => runAction(context, ref,
                        () => repo.setMachineRestartedAt(wo.id, ref.read(nowProvider)())),
                    child: Text(l10n.restartNow),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: OutlinedButton(
                    key: const Key('restart-pick'),
                    onPressed: () async {
                      final picked = await pickFactoryTime(context, wo.machineRestartedAt ?? ref.read(nowProvider)());
                      if (picked == null || !context.mounted) return;
                      await runAction(context, ref, () => repo.setMachineRestartedAt(wo.id, picked));
                    },
                    child: Text(l10n.restartPick),
                  ),
                ),
              ],
            ),
          ),
        ] else if (wo.downtimeStart != null && wo.downtimeEnd != null)
          InfoRow(l10n.restartTime, Ltr(formatDateTime(wo.downtimeEnd))),
      ],
    );
  }
}

// ---- Photos et signature (ADR 0014 §8) ----

class PhotosSection extends ConsumerWidget {
  const PhotosSection(this.wo, {super.key});

  final WorkOrder wo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final attachments = (ref.watch(workOrderAttachmentsProvider(wo.id)).value ?? const <Attachment>[])
        .where((a) => a.kind != AttachmentKind.taskPhoto && a.kind != AttachmentKind.lotoProof)
        .toList();
    final repo = ref.read(executionRepositoryProvider);
    final sent = attachments.where((a) => a.uploaded).length;
    Future<void> photo(String kind) async {
      final path = await takePhoto(context, ref);
      if (path == null || !context.mounted) return;
      await runAction(context, ref, () => repo.addWorkOrderPhoto(wo.id, kind, path), success: l10n.photoSaved);
    }

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        SectionTitle(l10n.photos, trailing: sent > 0 ? Text(l10n.attachmentsSent(sent)) : null),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Wrap(
            spacing: 12,
            runSpacing: 12,
            children: [
              OutlinedButton.icon(
                key: const Key('photo-before'),
                onPressed: () => photo(AttachmentKind.photoBefore),
                icon: const Icon(Icons.photo_camera),
                label: Text(l10n.photoBefore),
              ),
              OutlinedButton.icon(
                key: const Key('photo-after'),
                onPressed: () => photo(AttachmentKind.photoAfter),
                icon: const Icon(Icons.photo_camera),
                label: Text(l10n.photoAfter),
              ),
              OutlinedButton.icon(
                key: const Key('signature'),
                onPressed: () async {
                  final png = await Navigator.of(context)
                      .push(MaterialPageRoute<SignatureResult>(builder: (_) => const SignatureScreen()));
                  if (png == null || !context.mounted) return;
                  await runAction(context, ref, () => repo.addSignature(wo.id, png), success: l10n.signatureSaved);
                },
                icon: const Icon(Icons.draw),
                label: Text(l10n.signature),
              ),
            ],
          ),
        ),
        for (final a in attachments.where((a) => !a.uploaded))
          ListTile(
            leading: Icon(a.kind == AttachmentKind.signature ? Icons.draw : Icons.image_outlined),
            title: Text(l10n.attachmentKind(a.kind)),
            subtitle: Ltr(formatDateTime(a.createdAt)),
            trailing: const PendingMark(),
          ),
      ],
    );
  }
}
