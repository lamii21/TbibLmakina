import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../app/providers.dart';
import '../../theme.dart';
import '../common/labels.dart';

/// Choix FR / العربية, disponible dès l'écran de connexion (EI-04).
class LanguageSelector extends ConsumerWidget {
  const LanguageSelector({super.key, this.compact = false});

  /// Sans l'option « langue du téléphone » (écran de connexion).
  final bool compact;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final settings = ref.watch(settingsProvider);
    final current = settings.locale?.languageCode ?? (compact ? Localizations.localeOf(context).languageCode : 'system');
    return SegmentedButton<String>(
      key: const Key('language-selector'),
      showSelectedIcon: false,
      style: SegmentedButton.styleFrom(minimumSize: const Size(72, AppTheme.minTouch)),
      segments: [
        if (!compact) ButtonSegment(value: 'system', label: Text(context.l10n.languageSystem)),
        const ButtonSegment(value: 'fr', label: Text('Français')),
        const ButtonSegment(value: 'ar', label: Text('العربية')),
      ],
      selected: {current},
      onSelectionChanged: (values) {
        final value = values.single;
        ref.read(settingsProvider.notifier).update(value == 'system'
            ? settings.copyWith(clearLocale: true)
            : settings.copyWith(locale: Locale(value)));
      },
    );
  }
}
