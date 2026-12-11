import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../../core/time.dart';
import '../../data/local/database.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import 'actions.dart';

// Chaque dialogue garde ses contrôleurs : ils ne sont libérés qu'après l'animation de fermeture.

double? parseDecimal(String? text) => double.tryParse((text ?? '').trim().replaceAll(',', '.'));

final _decimalInput = [FilteringTextInputFormatter.allow(RegExp(r'[0-9.,]'))];

/// Valeur mesurée d'une étape MEASURE, avec un commentaire facultatif.
class MeasureDialog extends StatefulWidget {
  const MeasureDialog(this.task, {super.key});

  final WorkOrderTask task;

  @override
  State<MeasureDialog> createState() => _MeasureDialogState();
}

typedef Measure = ({double value, String? comment});

class _MeasureDialogState extends State<MeasureDialog> {
  late final _value = TextEditingController(text: formatNumber(widget.task.measuredValue));
  late final _comment = TextEditingController(text: widget.task.comment ?? '');
  final _formKey = GlobalKey<FormState>();

  @override
  void dispose() {
    _value.dispose();
    _comment.dispose();
    super.dispose();
  }

  void _save() {
    if (!_formKey.currentState!.validate()) return;
    Navigator.pop<Measure>(context, (value: parseDecimal(_value.text)!, comment: _comment.text));
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final task = widget.task;
    return AlertDialog(
      title: Text(task.label),
      content: Form(
        key: _formKey,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (task.minValue != null || task.maxValue != null)
              Padding(
                padding: const EdgeInsets.only(bottom: 12),
                child: Ltr('${l10n.tolerance} : ${formatNumber(task.minValue)} – ${formatNumber(task.maxValue)} ${task.unit ?? ''}'),
              ),
            TextFormField(
              key: const Key('measure-value'),
              controller: _value,
              autofocus: true,
              textDirection: TextDirection.ltr,
              style: const TextStyle(fontSize: 24),
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
              inputFormatters: _decimalInput,
              decoration: InputDecoration(labelText: l10n.readingValue(task.unit ?? '')),
              validator: (v) => parseDecimal(v) == null ? l10n.invalidNumber : null,
            ),
            const SizedBox(height: 12),
            TextFormField(controller: _comment, decoration: InputDecoration(labelText: l10n.comment)),
          ],
        ),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: Text(l10n.cancel)),
        FilledButton(key: const Key('measure-save'), onPressed: _save, child: Text(l10n.save)),
      ],
    );
  }
}

/// Quantité d'un retour (au plus [max]).
class QuantityDialog extends StatefulWidget {
  const QuantityDialog({super.key, required this.title, this.max});

  final String title;
  final double? max;

  @override
  State<QuantityDialog> createState() => _QuantityDialogState();
}

class _QuantityDialogState extends State<QuantityDialog> {
  final _controller = TextEditingController(text: '1');
  final _formKey = GlobalKey<FormState>();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  void _save() {
    if (_formKey.currentState!.validate()) Navigator.pop(context, parseDecimal(_controller.text));
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    return AlertDialog(
      title: Text(widget.title),
      content: Form(
        key: _formKey,
        child: TextFormField(
          key: const Key('quantity-value'),
          controller: _controller,
          autofocus: true,
          textDirection: TextDirection.ltr,
          style: const TextStyle(fontSize: 24),
          keyboardType: const TextInputType.numberWithOptions(decimal: true),
          inputFormatters: _decimalInput,
          decoration: InputDecoration(labelText: l10n.quantity),
          validator: (v) {
            final q = parseDecimal(v);
            if (q == null || q <= 0) return l10n.invalidNumber;
            if (widget.max != null && q > widget.max!) return l10n.returnExceeds(formatNumber(widget.max));
            return null;
          },
        ),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: Text(l10n.cancel)),
        FilledButton(key: const Key('quantity-save'), onPressed: _save, child: Text(l10n.save)),
      ],
    );
  }
}

typedef PartIssue = ({Part part, double quantity});

/// Sortie de pièce : pièces réservées sur l'OT et pièces compatibles de la machine.
class IssuePartDialog extends StatefulWidget {
  const IssuePartDialog(this.parts, {super.key});

  final List<Part> parts;

  @override
  State<IssuePartDialog> createState() => _IssuePartDialogState();
}

class _IssuePartDialogState extends State<IssuePartDialog> {
  final _quantity = TextEditingController(text: '1');
  final _formKey = GlobalKey<FormState>();
  late Part? _part = widget.parts.length == 1 ? widget.parts.single : null;

  @override
  void dispose() {
    _quantity.dispose();
    super.dispose();
  }

  void _save() {
    if (_part == null || !_formKey.currentState!.validate()) return;
    Navigator.pop<PartIssue>(context, (part: _part!, quantity: parseDecimal(_quantity.text)!));
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final quantity = parseDecimal(_quantity.text);
    final available = _part?.quantityAvailable;
    return AlertDialog(
      title: Text(l10n.issuePart),
      content: Form(
        key: _formKey,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              RadioGroup<String>(
                groupValue: _part?.id,
                onChanged: (id) => setState(() => _part = widget.parts.firstWhere((p) => p.id == id)),
                child: Column(
                  children: [
                    for (final part in widget.parts)
                      RadioListTile<String>(
                        key: Key('pick-part-${part.reference}'),
                        value: part.id,
                        contentPadding: EdgeInsets.zero,
                        title: Text(part.name),
                        subtitle: Ltr('${part.reference} · ${l10n.available('${formatNumber(part.quantityAvailable)} ${part.unit}')}'),
                      ),
                  ],
                ),
              ),
              const SizedBox(height: 8),
              TextFormField(
                key: const Key('quantity-value'),
                controller: _quantity,
                textDirection: TextDirection.ltr,
                style: const TextStyle(fontSize: 24),
                keyboardType: const TextInputType.numberWithOptions(decimal: true),
                inputFormatters: _decimalInput,
                decoration: InputDecoration(labelText: l10n.quantity),
                onChanged: (_) => setState(() {}),
                validator: (v) {
                  final q = parseDecimal(v);
                  return q == null || q <= 0 ? l10n.invalidNumber : null;
                },
              ),
              if (quantity != null && available != null && quantity > available)
                Padding(
                  padding: const EdgeInsets.only(top: 8),
                  child: Text(l10n.overAvailable, style: TextStyle(color: AppTheme.warning(context))),
                ),
            ],
          ),
        ),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: Text(l10n.cancel)),
        FilledButton(key: const Key('issue-save'), onPressed: _part == null ? null : _save, child: Text(l10n.save)),
      ],
    );
  }
}

typedef LaborRange = ({DateTime start, DateTime end});

/// Temps saisi après coup : heures de début et de fin, aujourd'hui, heure de l'usine.
class LaborDialog extends StatefulWidget {
  const LaborDialog({super.key, required this.now});

  final DateTime now;

  @override
  State<LaborDialog> createState() => _LaborDialogState();
}

class _LaborDialogState extends State<LaborDialog> {
  late DateTime _start = widget.now.subtract(const Duration(minutes: 30));
  late DateTime _end = widget.now;

  bool get _valid => _end.isAfter(_start) && !_end.isAfter(widget.now.add(const Duration(minutes: 5)));

  Future<void> _pick(bool start) async {
    final picked = await pickFactoryTime(context, start ? _start : _end);
    if (picked != null) setState(() => start ? _start = picked : _end = picked);
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    return AlertDialog(
      title: Text(l10n.addLabor),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          OutlinedButton.icon(
            key: const Key('labor-start'),
            onPressed: () => _pick(true),
            icon: const Icon(Icons.play_arrow),
            label: Text('${l10n.laborStart} : ${formatTime(_start)}'),
          ),
          const SizedBox(height: 12),
          OutlinedButton.icon(
            key: const Key('labor-end'),
            onPressed: () => _pick(false),
            icon: const Icon(Icons.stop),
            label: Text('${l10n.laborEnd} : ${formatTime(_end)}'),
          ),
          if (!_valid)
            Padding(
              padding: const EdgeInsets.only(top: 8),
              child: Text(l10n.laborInvalid, style: TextStyle(color: AppTheme.danger(context))),
            ),
        ],
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: Text(l10n.cancel)),
        FilledButton(
          key: const Key('labor-save'),
          onPressed: _valid ? () => Navigator.pop<LaborRange>(context, (start: _start, end: _end)) : null,
          child: Text(l10n.save),
        ),
      ],
    );
  }
}
