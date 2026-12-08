import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/providers.dart';
import '../common/labels.dart';

/// Lance une synchro et affiche le résultat en bas de l'écran.
Future<void> runSync(BuildContext context, WidgetRef ref) async {
  final l10n = context.l10n;
  final messenger = ScaffoldMessenger.of(context);
  final outcome = await ref.read(syncServiceProvider).sync();
  final String message;
  if (outcome.sessionExpired) {
    message = l10n.sessionExpired;
  } else if (outcome.offline) {
    message = l10n.syncResultOffline;
  } else if (outcome.errorCode != null) {
    message = l10n.errorMessage(outcome.errorCode!);
  } else if (outcome.report.failed > 0) {
    message = l10n.syncFailed(outcome.report.failed);
  } else {
    message = l10n.syncResultDone;
  }
  messenger.showSnackBar(SnackBar(content: Text(message, style: const TextStyle(fontSize: 16))));
}
