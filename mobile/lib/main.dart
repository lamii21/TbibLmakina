import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';

import 'theme.dart';

void main() {
  runApp(const TbibLmakinaApp());
}

/// Application technicien TbibLmakina (squelette, aucune fonctionnalité métier).
class TbibLmakinaApp extends StatelessWidget {
  const TbibLmakinaApp({super.key, this.locale});

  /// Langue forcée (tests) ; sinon langue du téléphone, repli sur le français.
  final Locale? locale;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'TbibLmakina',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light(),
      darkTheme: AppTheme.dark(),
      locale: locale,
      supportedLocales: const [Locale('fr'), Locale('ar')],
      localizationsDelegates: GlobalMaterialLocalizations.delegates,
      home: const HomeScreen(),
    );
  }
}

class HomeScreen extends StatelessWidget {
  const HomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final isArabic = Localizations.localeOf(context).languageCode == 'ar';
    final textTheme = Theme.of(context).textTheme;

    return Scaffold(
      appBar: AppBar(title: Text(isArabic ? 'طبيب الماكينة' : 'TbibLmakina')),
      body: Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.monitor_heart_outlined, size: 72, color: AppColors.orange),
              const SizedBox(height: 16),
              Text(
                isArabic ? 'طبيب الماكينة، تا بلا ريزو' : 'Tbib lmakina, ta bla réseau',
                style: textTheme.titleLarge,
                textAlign: TextAlign.center,
              ),
            ],
          ),
        ),
      ),
    );
  }
}
