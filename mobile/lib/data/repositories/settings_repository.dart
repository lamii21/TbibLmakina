import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Préférences de l'appareil (pas du compte) : langue et thème. Gardées hors de la base chiffrée pour
/// être lues avant la connexion.
class AppSettings {
  const AppSettings({this.locale, this.themeMode = ThemeMode.system});

  /// Null : langue du téléphone (repli sur le français).
  final Locale? locale;
  final ThemeMode themeMode;

  AppSettings copyWith({Locale? locale, bool clearLocale = false, ThemeMode? themeMode}) => AppSettings(
    locale: clearLocale ? null : (locale ?? this.locale),
    themeMode: themeMode ?? this.themeMode,
  );
}

class SettingsRepository {
  /// Créé à la première lecture : les tests remplacent [load] et [save] sans plugin.
  SettingsRepository([SharedPreferencesAsync? prefs]) : _instance = prefs;

  SharedPreferencesAsync? _instance;

  SharedPreferencesAsync get _prefs => _instance ??= SharedPreferencesAsync();

  static const _localeKey = 'locale';
  static const _themeKey = 'theme_mode';

  Future<AppSettings> load() async {
    final locale = await _prefs.getString(_localeKey);
    final theme = await _prefs.getString(_themeKey);
    return AppSettings(
      locale: locale == null ? null : Locale(locale),
      themeMode: ThemeMode.values.firstWhere((m) => m.name == theme, orElse: () => ThemeMode.system),
    );
  }

  Future<void> save(AppSettings settings) async {
    final locale = settings.locale;
    if (locale == null) {
      await _prefs.remove(_localeKey);
    } else {
      await _prefs.setString(_localeKey, locale.languageCode);
    }
    await _prefs.setString(_themeKey, settings.themeMode.name);
  }
}
