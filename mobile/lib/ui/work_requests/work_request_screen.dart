import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../app/providers.dart';
import '../../data/local/database.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import '../work_orders/actions.dart';

/// DI rapide depuis le dossier d'une machine scannée (EF-10) : description, urgence, machine à l'arrêt,
/// symptôme et jusqu'à 5 photos. Enregistrée hors ligne, envoyée avec son `id` client.
class WorkRequestScreen extends ConsumerStatefulWidget {
  const WorkRequestScreen({super.key, required this.equipmentId});

  final String equipmentId;

  @override
  ConsumerState<WorkRequestScreen> createState() => _WorkRequestScreenState();
}

class _WorkRequestScreenState extends ConsumerState<WorkRequestScreen> {
  final _description = TextEditingController();
  final _formKey = GlobalKey<FormState>();
  String _urgency = 'MEDIUM';
  bool _stopped = false;
  String? _symptom;
  final _photos = <String>[];
  bool _saving = false;

  @override
  void dispose() {
    _description.dispose();
    super.dispose();
  }

  Future<void> _addPhoto() async {
    final path = await takePhoto(context, ref);
    if (path != null && mounted) setState(() => _photos.add(path));
  }

  Future<void> _send() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() => _saving = true);
    final l10n = context.l10n;
    final ok = await runAction(context, ref, () => ref.read(executionRepositoryProvider).createWorkRequest(
      equipmentId: widget.equipmentId,
      description: _description.text,
      urgency: _urgency,
      equipmentStopped: _stopped,
      symptomCodeId: _symptom,
      photos: _photos,
    ), success: l10n.workRequestSaved);
    if (!mounted) return;
    if (ok) {
      context.pop();
    } else {
      setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final equipment = ref.watch(equipmentProvider(widget.equipmentId)).value;
    final symptoms = (ref.watch(failureCodesProvider).value ?? const <FailureCode>[])
        .where((c) => c.type == 'SYMPTOM' && (c.equipmentFamily == null || c.equipmentFamily == equipment?.family))
        .toList()
      ..sort((a, b) => a.code.compareTo(b.code));
    return Scaffold(
      appBar: AppBar(title: Text(l10n.workRequestTitle)),
      body: Form(
        key: _formKey,
        child: ListView(
          key: const Key('work-request-list'),
          padding: const EdgeInsets.all(16),
          children: [
            if (equipment != null) ...[
              Ltr(equipment.code, style: Theme.of(context).textTheme.titleLarge),
              Text(equipment.name, style: Theme.of(context).textTheme.titleMedium),
              const SizedBox(height: 16),
            ],
            TextFormField(
              key: const Key('wr-description'),
              controller: _description,
              minLines: 3,
              maxLines: 6,
              maxLength: 2000,
              decoration: InputDecoration(labelText: l10n.whatHappens, alignLabelWithHint: true),
              validator: (v) => (v ?? '').trim().isEmpty ? l10n.fieldRequired : null,
            ),
            Text(l10n.urgency, style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 8),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                for (final u in const ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'])
                  ChoiceChip(
                    key: Key('urgency-$u'),
                    label: Padding(padding: const EdgeInsets.symmetric(vertical: 8), child: Text(l10n.priority(u))),
                    selected: _urgency == u,
                    onSelected: (_) => setState(() => _urgency = u),
                  ),
              ],
            ),
            const SizedBox(height: 8),
            SwitchListTile(
              key: const Key('wr-stopped'),
              contentPadding: EdgeInsets.zero,
              value: _stopped,
              onChanged: (v) => setState(() => _stopped = v),
              title: Text(l10n.machineStopped, style: const TextStyle(fontSize: 18)),
            ),
            DropdownButtonFormField<String?>(
              key: const Key('wr-symptom'),
              initialValue: _symptom,
              isExpanded: true,
              itemHeight: AppTheme.minTouch,
              decoration: InputDecoration(labelText: l10n.symptomOptional),
              items: [
                DropdownMenuItem<String?>(value: null, child: Text(l10n.noCode)),
                for (final c in symptoms)
                  DropdownMenuItem<String?>(
                    value: c.id,
                    child: Text('${c.code} · ${context.isArabic ? (c.labelAr ?? c.labelFr) : c.labelFr}',
                        overflow: TextOverflow.ellipsis),
                  ),
              ],
              onChanged: (v) => setState(() => _symptom = v),
            ),
            const SizedBox(height: 16),
            OutlinedButton.icon(
              key: const Key('wr-photo'),
              onPressed: _photos.length >= 5 ? null : _addPhoto,
              icon: const Icon(Icons.photo_camera),
              label: Text('${l10n.addPhoto} · ${l10n.photosCount(_photos.length)}'),
            ),
            const SizedBox(height: 24),
            FilledButton.icon(
              key: const Key('wr-send'),
              onPressed: _saving ? null : _send,
              icon: const Icon(Icons.send),
              label: Text(l10n.send),
            ),
          ],
        ),
      ),
    );
  }
}
