import 'package:flutter/material.dart' hide Badge;
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:open_filex/open_filex.dart';

import '../../app/providers.dart';
import '../../app/router.dart';
import '../../core/time.dart';
import '../../data/local/database.dart';
import '../../data/remote/api_error.dart';
import '../../data/repositories/auth_repository.dart';
import '../../data/repositories/document_cache.dart';
import '../../data/repositories/equipment_repository.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import '../home/home_screen.dart';

/// « Dossier médical » de la machine : bilan de santé, compteurs, OT, historique, documents, pièces.
class EquipmentScreen extends ConsumerWidget {
  const EquipmentScreen({super.key, required this.equipmentId});

  final String equipmentId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final equipment = ref.watch(equipmentProvider(equipmentId));
    return Scaffold(
      appBar: AppBar(title: Text(l10n.equipmentTitle)),
      body: switch (equipment) {
        AsyncData(value: final eq?) => _EquipmentBody(eq),
        AsyncData() => EmptyState(l10n.notFound, icon: Icons.search_off),
        AsyncError() => EmptyState(l10n.errorGeneric('DB')),
        _ => const Center(child: CircularProgressIndicator()),
      },
    );
  }
}

class _EquipmentBody extends ConsumerWidget {
  const _EquipmentBody(this.eq);

  final EquipmentItem eq;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final theme = Theme.of(context);
    final meters = ref.watch(equipmentMetersProvider(eq.id)).value ?? const <Meter>[];
    final orders = ref.watch(equipmentWorkOrdersProvider(eq.id)).value ?? const <WorkOrder>[];
    final history = ref.watch(equipmentHistoryProvider(eq.id)).value ?? const <EquipmentHistoryEntry>[];
    final documents = ref.watch(equipmentDocumentsProvider(eq.id)).value ?? const <EquipmentDocument>[];
    final parts = ref.watch(equipmentPartsProvider(eq.id)).value ?? const <Part>[];
    final user = ref.watch(currentUserProvider);
    final canRecord = user?.can('METER_READING_CREATE') ?? false;
    final canReport = user?.can('WORK_REQUEST_CREATE') ?? false;
    final now = ref.watch(nowProvider)();
    return ListView(
      padding: const EdgeInsets.only(bottom: 32),
      children: [
        Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Ltr(eq.code, style: theme.textTheme.titleLarge?.copyWith(fontWeight: FontWeight.w800)),
              Text(eq.name, style: theme.textTheme.headlineSmall),
              const SizedBox(height: 10),
              Wrap(
                spacing: 8,
                runSpacing: 6,
                children: [
                  EquipmentStatusBadge(eq.status),
                  if (eq.criticality != null)
                    Badge('${l10n.criticality} ${eq.criticality} · ${l10n.criticalityLabel(eq.criticality)}',
                        tone: eq.criticality == 'A' ? BadgeTone.danger : BadgeTone.neutral),
                ],
              ),
            ],
          ),
        ),
        if (canReport)
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 8),
            child: FilledButton.icon(
              key: const Key('report-failure'),
              style: FilledButton.styleFrom(backgroundColor: AppColors.orange, foregroundColor: Colors.black),
              onPressed: () => context.push(Routes.newWorkRequest(eq.id)),
              icon: const Icon(Icons.report_problem),
              label: Text(l10n.reportFailure),
            ),
          ),
        if (eq.areaName != null) InfoRow(l10n.area, Text(eq.areaName!)),
        if (eq.brand != null || eq.model != null)
          InfoRow(l10n.brandModel, Text([eq.brand, eq.model].whereType<String>().join(' · '))),
        if (eq.serialNumber != null) InfoRow(l10n.serialNumber, Ltr(eq.serialNumber!)),
        if (eq.detailsSyncedAt == null)
          Padding(
            padding: const EdgeInsets.all(16),
            child: Text(l10n.equipmentDetailsMissing, style: TextStyle(color: theme.colorScheme.onSurfaceVariant)),
          ),
        SectionTitle(l10n.meters),
        if (meters.isEmpty) EmptyState(l10n.noMeters, icon: Icons.speed),
        for (final meter in meters)
          ListTile(
            minTileHeight: AppTheme.minTouch,
            leading: const Icon(Icons.speed, size: 32),
            title: Text(meter.name),
            subtitle: meter.lastReadingAt == null ? null : Ltr(l10n.lastReading(formatDateTime(meter.lastReadingAt))),
            trailing: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Ltr('${formatNumber(meter.currentValue)} ${meter.unit}',
                    style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w700)),
                if (canRecord)
                  IconButton(
                    key: Key('record-reading-${meter.id}'),
                    tooltip: l10n.recordReading,
                    icon: const Icon(Icons.edit_note, size: 32),
                    onPressed: () => showReadingDialog(context, ref, meter),
                  ),
              ],
            ),
          ),
        if (orders.isNotEmpty) ...[
          SectionTitle(l10n.openWorkOrders),
          for (final wo in orders) WorkOrderCard(wo, now: now),
        ],
        SectionTitle(l10n.history),
        if (history.isEmpty) EmptyState(l10n.noHistory, icon: Icons.history),
        for (final event in history)
          ListTile(
            leading: Icon(switch (event.kind) {
              'WORK_REQUEST' => Icons.report_problem_outlined,
              'PART_CONSUMPTION' => Icons.inventory_2_outlined,
              _ => Icons.build_outlined,
            }),
            title: Text(event.title ?? l10n.historyKind(event.kind)),
            subtitle: Ltr([formatDate(event.occurredAt), ?event.reference].join(' · ')),
            trailing: event.status != null && event.kind == 'WORK_ORDER'
                ? WorkOrderStatusBadge(event.status!)
                : (event.quantity != null ? Ltr(formatNumber(event.quantity)) : null),
          ),
        SectionTitle(l10n.documents),
        if (documents.isEmpty) EmptyState(l10n.noDocuments, icon: Icons.description_outlined),
        for (final doc in documents) _DocumentTile(doc),
        if (parts.isNotEmpty) ...[
          SectionTitle(l10n.compatibleParts),
          for (final part in parts)
            ListTile(
              leading: const Icon(Icons.inventory_2_outlined),
              title: Text(part.name),
              subtitle: Ltr(part.reference),
              trailing: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Ltr('${formatNumber(part.quantityAvailable)} ${part.unit}',
                      style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 16)),
                  if (part.belowMinimum)
                    Text(l10n.belowMinimum, style: TextStyle(color: AppTheme.danger(context), fontSize: 14)),
                ],
              ),
            ),
        ],
      ],
    );
  }
}

class _DocumentTile extends ConsumerStatefulWidget {
  const _DocumentTile(this.doc);

  final EquipmentDocument doc;

  @override
  ConsumerState<_DocumentTile> createState() => _DocumentTileState();
}

class _DocumentTileState extends ConsumerState<_DocumentTile> {
  bool _opening = false;

  Future<void> _open() async {
    final l10n = context.l10n;
    final messenger = ScaffoldMessenger.of(context);
    setState(() => _opening = true);
    try {
      final path = await ref.read(documentCacheProvider).open(widget.doc);
      final result = await OpenFilex.open(path, type: widget.doc.contentType);
      if (result.type != ResultType.done) {
        messenger.showSnackBar(SnackBar(content: Text(l10n.documentOpenFailed)));
      }
    } on DocumentUnavailableOffline {
      messenger.showSnackBar(SnackBar(content: Text(l10n.documentOffline)));
    } on ApiError catch (e) {
      messenger.showSnackBar(SnackBar(content: Text(l10n.errorMessage(e.code))));
    } finally {
      if (mounted) setState(() => _opening = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final doc = widget.doc;
    final cached = doc.localPath != null;
    return ListTile(
      minTileHeight: AppTheme.minTouch,
      leading: Icon(doc.contentType == 'application/pdf' ? Icons.picture_as_pdf : Icons.image_outlined, size: 32),
      title: Text(doc.title),
      subtitle: Ltr('${(doc.sizeBytes / 1024 / 1024).toStringAsFixed(1)} Mo'),
      trailing: _opening
          ? const SizedBox.square(dimension: 24, child: CircularProgressIndicator(strokeWidth: 3))
          : Icon(cached ? Icons.offline_pin : Icons.cloud_download_outlined,
              color: cached ? AppTheme.ok(context) : null),
      onTap: _opening ? null : _open,
    );
  }
}

/// Saisie d'un relevé : enregistré dans la base locale et la file, envoyé dès que le réseau est là.
Future<void> showReadingDialog(BuildContext context, WidgetRef ref, Meter meter) async {
  final l10n = context.l10n;
  final messenger = ScaffoldMessenger.of(context);
  final value = await showDialog<double>(context: context, builder: (_) => ReadingDialog(meter));
  if (value == null) return;
  try {
    await ref.read(equipmentRepositoryProvider).recordReading(meter, value);
    messenger.showSnackBar(SnackBar(content: Text(l10n.readingSaved)));
    ref.read(syncTriggerProvider).pushSoon();
  } on ReadingDecreasing catch (e) {
    messenger.showSnackBar(SnackBar(content: Text(l10n.readingDecreasing(formatNumber(e.previous)))));
  }
}

/// Le dialogue garde son contrôleur : il n'est libéré qu'après l'animation de fermeture.
class ReadingDialog extends StatefulWidget {
  const ReadingDialog(this.meter, {super.key});

  final Meter meter;

  @override
  State<ReadingDialog> createState() => _ReadingDialogState();
}

class _ReadingDialogState extends State<ReadingDialog> {
  final _controller = TextEditingController();
  final _formKey = GlobalKey<FormState>();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  double? _parse(String? text) => double.tryParse((text ?? '').trim().replaceAll(',', '.'));

  void _save() {
    if (_formKey.currentState!.validate()) Navigator.pop(context, _parse(_controller.text));
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final meter = widget.meter;
    return AlertDialog(
      title: Text('${l10n.recordReading} · ${meter.name}'),
      content: Form(
        key: _formKey,
        child: TextFormField(
          key: const Key('reading-value'),
          controller: _controller,
          autofocus: true,
          textDirection: TextDirection.ltr,
          style: const TextStyle(fontSize: 24),
          keyboardType: const TextInputType.numberWithOptions(decimal: true),
          inputFormatters: [FilteringTextInputFormatter.allow(RegExp(r'[0-9.,]'))],
          decoration: InputDecoration(labelText: l10n.readingValue(meter.unit)),
          validator: (v) {
            final parsed = _parse(v);
            if (parsed == null) return l10n.invalidNumber;
            if (!readingAccepted(kind: meter.kind, value: parsed, previous: meter.currentValue)) {
              return l10n.readingDecreasing(formatNumber(meter.currentValue));
            }
            return null;
          },
          onFieldSubmitted: (_) => _save(),
        ),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: Text(l10n.cancel)),
        FilledButton(key: const Key('reading-save'), onPressed: _save, child: Text(l10n.save)),
      ],
    );
  }
}
