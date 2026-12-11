import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/providers.dart';
import '../../core/time.dart';
import '../../data/repositories/execution_repository.dart';
import '../common/labels.dart';

/// Exécute une saisie locale ; en cas de refus sur le téléphone, explique pourquoi. Après une saisie
/// réussie, tente l'envoi de la file (sans attendre le réseau).
Future<bool> runAction(BuildContext context, WidgetRef ref, Future<void> Function() action, {String? success}) async {
  final l10n = context.l10n;
  final messenger = ScaffoldMessenger.of(context);
  void show(String message) =>
      messenger.showSnackBar(SnackBar(content: Text(message, style: const TextStyle(fontSize: 16))));
  try {
    await action();
  } on TransitionBlocked catch (e) {
    show([l10n.missingToFinish, for (final p in e.missing) '• ${l10n.precondition(p)}'].join('\n'));
    return false;
  } on LockoutIncomplete catch (e) {
    show([
      if (e.uncheckedSteps > 0) l10n.lockoutUnchecked(e.uncheckedSteps),
      if (!e.proofPhoto) l10n.lockoutNoProof,
    ].join(' · '));
    return false;
  } on ReturnExceedsIssued catch (e) {
    show(l10n.returnExceeds(formatNumber(e.issued)));
    return false;
  } on InvalidLaborTime {
    show(l10n.laborInvalid);
    return false;
  } on ActionNotAllowed {
    show(l10n.notAllowedNow);
    return false;
  }
  if (success != null) show(success);
  ref.read(syncTriggerProvider).pushSoon();
  return true;
}

/// Ouvre l'appareil photo ; null si le technicien annule ou si la caméra est indisponible.
Future<String?> takePhoto(BuildContext context, WidgetRef ref) async {
  final messenger = ScaffoldMessenger.of(context);
  final message = context.l10n.cameraUnavailable;
  try {
    return await ref.read(photoSourceProvider).take();
  } on PlatformException {
    messenger.showSnackBar(SnackBar(content: Text(message)));
    return null;
  }
}

/// Sélecteur d'heure de l'usine, le jour de [reference] ; renvoie un instant UTC.
Future<DateTime?> pickFactoryTime(BuildContext context, DateTime reference) async {
  final local = inFactoryZone(reference);
  final picked = await showTimePicker(
    context: context,
    initialTime: TimeOfDay(hour: local.hour, minute: local.minute),
    builder: (context, child) => MediaQuery(
      data: MediaQuery.of(context).copyWith(alwaysUse24HourFormat: true),
      child: child!,
    ),
  );
  return picked == null ? null : factoryTime(reference, picked.hour, picked.minute);
}
