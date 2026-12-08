import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../l10n/gen/app_localizations.dart';
import '../theme.dart';
import 'providers.dart';
import 'router.dart';

/// Application technicien TbibLmakina.
class TbibLmakinaApp extends ConsumerWidget {
  const TbibLmakinaApp({super.key, this.watchConnectivity = true});

  /// Désactivé dans les tests (pas de plugin réseau).
  final bool watchConnectivity;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    if (watchConnectivity) ref.watch(connectivityWatcherProvider);
    final settings = ref.watch(settingsProvider);
    return MaterialApp.router(
      onGenerateTitle: (context) => AppLocalizations.of(context).appTitle,
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light(),
      darkTheme: AppTheme.dark(),
      themeMode: settings.themeMode,
      locale: settings.locale,
      supportedLocales: AppLocalizations.supportedLocales,
      localizationsDelegates: AppLocalizations.localizationsDelegates,
      localeResolutionCallback: (device, supported) =>
          supported.firstWhere((l) => l.languageCode == device?.languageCode, orElse: () => const Locale('fr')),
      routerConfig: ref.watch(routerProvider),
    );
  }
}
