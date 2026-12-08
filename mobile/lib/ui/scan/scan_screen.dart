import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:mobile_scanner/mobile_scanner.dart';

import '../../app/providers.dart';
import '../../app/router.dart';
import '../../data/remote/api_error.dart';
import '../../data/repositories/equipment_repository.dart';
import '../../theme.dart';
import '../common/labels.dart';

/// Scan du QR d'une machine, résolu dans la base locale (hors ligne), puis fiche équipement.
class ScanScreen extends ConsumerStatefulWidget {
  const ScanScreen({super.key});

  @override
  ConsumerState<ScanScreen> createState() => _ScanScreenState();
}

class _ScanScreenState extends ConsumerState<ScanScreen> {
  MobileScannerController? _controller;
  bool _resolving = false;
  String? _error;

  /// Dernier code refusé : la caméra le relit en continu, on ne le résout qu'une fois.
  String? _lastRefused;

  @override
  void initState() {
    super.initState();
    if (ref.read(cameraScannerEnabledProvider)) {
      _controller = MobileScannerController(formats: const [BarcodeFormat.qrCode]);
    }
  }

  @override
  void dispose() {
    _controller?.dispose();
    super.dispose();
  }

  Future<void> _resolve(String raw, {bool fromCamera = false}) async {
    if (_resolving || (fromCamera && raw == _lastRefused)) return;
    final l10n = context.l10n;
    setState(() {
      _resolving = true;
      _error = null;
    });
    String? error;
    try {
      final equipment = await ref.read(equipmentRepositoryProvider).resolveQr(raw);
      if (!mounted) return;
      context.pushReplacement(Routes.equipment(equipment.id));
    } on EquipmentNotFound catch (e) {
      error = e.offline ? l10n.qrUnknownOffline : l10n.qrUnknown;
    } on ApiError catch (e) {
      error = l10n.errorMessage(e.code);
    }
    if (!mounted) return;
    setState(() {
      _resolving = false;
      _error = error;
      _lastRefused = error == null ? null : raw;
    });
  }

  Future<void> _manualEntry() async {
    final value = await showDialog<String>(context: context, builder: (_) => const ManualEntryDialog());
    if (value != null && value.trim().isNotEmpty) await _resolve(value.trim());
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final controller = _controller;
    return Scaffold(
      appBar: AppBar(
        title: Text(l10n.scanTitle),
        actions: [
          if (controller != null)
            IconButton(
              tooltip: l10n.torch,
              icon: const Icon(Icons.flashlight_on),
              onPressed: controller.toggleTorch,
            ),
        ],
      ),
      body: Column(
        children: [
          Expanded(
            child: controller == null
                ? const SizedBox.expand()
                : MobileScanner(
                    controller: controller,
                    onDetect: (capture) {
                      final raw = capture.barcodes.map((b) => b.rawValue).whereType<String>().firstOrNull;
                      if (raw != null) _resolve(raw, fromCamera: true);
                    },
                    errorBuilder: (context, error) => Center(
                      child: Padding(
                        padding: const EdgeInsets.all(24),
                        child: Text(
                          error.errorCode == MobileScannerErrorCode.permissionDenied
                              ? l10n.cameraDenied
                              : l10n.cameraError,
                          textAlign: TextAlign.center,
                          style: const TextStyle(color: Colors.white, fontSize: 18),
                        ),
                      ),
                    ),
                  ),
          ),
          Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                if (_resolving) const LinearProgressIndicator(),
                if (_error != null)
                  Container(
                    key: const Key('scan-error'),
                    margin: const EdgeInsets.only(bottom: 12),
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(color: AppTheme.danger(context), borderRadius: BorderRadius.circular(12)),
                    child: Text(_error!, style: const TextStyle(color: Colors.white, fontSize: 16)),
                  )
                else
                  Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: Text(l10n.scanHint, textAlign: TextAlign.center, style: Theme.of(context).textTheme.titleMedium),
                  ),
                OutlinedButton.icon(
                  key: const Key('manual-entry'),
                  onPressed: _manualEntry,
                  icon: const Icon(Icons.keyboard),
                  label: Text(l10n.manualEntry),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

/// Code de la machine (étiquette abîmée) ou jeton du QR, saisi à la main.
class ManualEntryDialog extends StatefulWidget {
  const ManualEntryDialog({super.key});

  @override
  State<ManualEntryDialog> createState() => _ManualEntryDialogState();
}

class _ManualEntryDialogState extends State<ManualEntryDialog> {
  final _controller = TextEditingController();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    return AlertDialog(
      title: Text(l10n.manualEntry),
      content: TextField(
        key: const Key('manual-qr'),
        controller: _controller,
        autofocus: true,
        textDirection: TextDirection.ltr,
        decoration: InputDecoration(labelText: l10n.manualEntryHint),
        onSubmitted: (v) => Navigator.pop(context, v),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: Text(l10n.cancel)),
        FilledButton(
          key: const Key('manual-qr-submit'),
          onPressed: () => Navigator.pop(context, _controller.text),
          child: Text(l10n.validate),
        ),
      ],
    );
  }
}
