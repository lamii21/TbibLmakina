import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/providers.dart';
import '../../data/repositories/auth_repository.dart';
import '../../theme.dart';
import '../common/labels.dart';
import '../common/widgets.dart';
import 'language_selector.dart';

class SettingsScreen extends ConsumerWidget {
  const SettingsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final l10n = context.l10n;
    final settings = ref.watch(settingsProvider);
    final user = ref.watch(currentUserProvider);
    final status = ref.watch(syncStatusProvider);
    return Scaffold(
      appBar: AppBar(title: Text(l10n.settings)),
      body: ListView(
        padding: const EdgeInsets.only(bottom: 32),
        children: [
          SectionTitle(l10n.language),
          const Padding(padding: EdgeInsets.symmetric(horizontal: 16), child: LanguageSelector()),
          SectionTitle(l10n.theme),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: SegmentedButton<ThemeMode>(
              key: const Key('theme-selector'),
              showSelectedIcon: false,
              style: SegmentedButton.styleFrom(minimumSize: const Size(72, AppTheme.minTouch)),
              segments: [
                ButtonSegment(value: ThemeMode.system, label: Text(l10n.themeSystem)),
                ButtonSegment(value: ThemeMode.light, icon: const Icon(Icons.light_mode), label: Text(l10n.themeLight)),
                ButtonSegment(value: ThemeMode.dark, icon: const Icon(Icons.dark_mode), label: Text(l10n.themeDark)),
              ],
              selected: {settings.themeMode},
              onSelectionChanged: (v) =>
                  ref.read(settingsProvider.notifier).update(settings.copyWith(themeMode: v.single)),
            ),
          ),
          if (user != null) ...[
            SectionTitle(l10n.account),
            ListTile(
              leading: const Icon(Icons.person, size: 32),
              title: Text(user.fullName),
              subtitle: Ltr(user.email),
            ),
            if (user.siteName != null) InfoRow(l10n.site, Text(user.siteName!)),
            InfoRow(
              l10n.notifications,
              Text(ref.watch(pushRegistrationProvider).available ? l10n.pushEnabled : l10n.pushDisabled,
                  key: const Key('push-status')),
            ),
            Padding(
              padding: const EdgeInsets.all(16),
              child: OutlinedButton.icon(
                key: const Key('logout'),
                icon: const Icon(Icons.logout),
                label: Text(l10n.logout),
                onPressed: () => _confirmLogout(context, ref, status.pending + status.failed),
              ),
            ),
          ],
          SectionTitle(l10n.about),
          InfoRow(l10n.server, Ltr(ref.watch(apiBaseUrlProvider))),
        ],
      ),
    );
  }

  Future<void> _confirmLogout(BuildContext context, WidgetRef ref, int pending) async {
    final l10n = context.l10n;
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(l10n.logoutConfirmTitle),
        content: Text(pending > 0 ? l10n.logoutConfirmPending(pending) : l10n.logoutConfirm),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: Text(l10n.cancel)),
          FilledButton(
            key: const Key('logout-confirm'),
            onPressed: () => Navigator.pop(context, true),
            child: Text(l10n.logout),
          ),
        ],
      ),
    );
    if (confirmed == true) await ref.read(sessionProvider.notifier).logout();
  }
}
