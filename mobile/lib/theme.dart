import 'package:flutter/material.dart';

/// Charte TbibLmakina : bleu nuit (primaire) et orange (accent).
class AppColors {
  AppColors._();

  static const navy = Color(0xFF0F2A3D);
  static const orange = Color(0xFFF28C28);

  // « Bilan de santé » et état de synchro : vert / orange / rouge, contrastes AA sur fond clair et sombre.
  static const ok = Color(0xFF1B7F3B);
  static const warning = Color(0xFFB45309);
  static const danger = Color(0xFFB91C1C);
  static const okDark = Color(0xFF4ADE80);
  static const warningDark = Color(0xFFFBBF24);
  static const dangerDark = Color(0xFFF87171);
}

/// Mode « gants » (EI-04) : cibles tactiles d'au moins 56 dp, textes grands, contraste fort,
/// thèmes clair et sombre (ENF-33).
class AppTheme {
  AppTheme._();

  /// Hauteur minimale d'une cible tactile.
  static const minTouch = 56.0;

  static ThemeData light() => _base(Brightness.light);

  static ThemeData dark() => _base(Brightness.dark);

  static ThemeData _base(Brightness brightness) {
    final light = brightness == Brightness.light;
    final scheme = ColorScheme.fromSeed(
      seedColor: AppColors.navy,
      brightness: brightness,
      primary: light ? AppColors.navy : const Color(0xFF9CC7E8),
      onPrimary: light ? Colors.white : AppColors.navy,
      secondary: AppColors.orange,
      onSecondary: Colors.black,
      surface: light ? Colors.white : const Color(0xFF0B1620),
      onSurface: light ? const Color(0xFF0B1620) : Colors.white,
      error: light ? AppColors.danger : AppColors.dangerDark,
    );
    const buttonSize = Size(minTouch, minTouch);
    const buttonText = TextStyle(fontSize: 18, fontWeight: FontWeight.w600);
    final buttonShape = RoundedRectangleBorder(borderRadius: BorderRadius.circular(12));
    final base = ThemeData(useMaterial3: true, colorScheme: scheme, brightness: brightness);
    final text = base.textTheme.apply(
      bodyColor: scheme.onSurface,
      displayColor: scheme.onSurface,
    );
    return base.copyWith(
      materialTapTargetSize: MaterialTapTargetSize.padded,
      visualDensity: VisualDensity.standard,
      textTheme: text.copyWith(
        bodyLarge: text.bodyLarge?.copyWith(fontSize: 18),
        bodyMedium: text.bodyMedium?.copyWith(fontSize: 17),
        bodySmall: text.bodySmall?.copyWith(fontSize: 15),
        titleMedium: text.titleMedium?.copyWith(fontSize: 19, fontWeight: FontWeight.w600),
        titleLarge: text.titleLarge?.copyWith(fontSize: 23, fontWeight: FontWeight.w700),
        labelLarge: text.labelLarge?.copyWith(fontSize: 18, fontWeight: FontWeight.w600),
      ),
      appBarTheme: AppBarTheme(
        backgroundColor: AppColors.navy,
        foregroundColor: Colors.white,
        toolbarHeight: 64,
        titleTextStyle: const TextStyle(fontSize: 21, fontWeight: FontWeight.w700, color: Colors.white),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(minimumSize: buttonSize, textStyle: buttonText, shape: buttonShape),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(minimumSize: buttonSize, textStyle: buttonText, shape: buttonShape),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          minimumSize: buttonSize,
          textStyle: buttonText,
          shape: buttonShape,
          side: BorderSide(color: scheme.onSurface, width: 1.5),
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(minimumSize: buttonSize, textStyle: buttonText),
      ),
      iconButtonTheme: IconButtonThemeData(
        style: IconButton.styleFrom(minimumSize: buttonSize, iconSize: 28),
      ),
      floatingActionButtonTheme: const FloatingActionButtonThemeData(
        backgroundColor: AppColors.orange,
        foregroundColor: Colors.black,
        sizeConstraints: BoxConstraints.tightFor(width: 72, height: 72),
        extendedSizeConstraints: BoxConstraints(minHeight: 64, minWidth: 64),
        extendedTextStyle: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
      ),
      inputDecorationTheme: InputDecorationTheme(
        border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
        labelStyle: const TextStyle(fontSize: 18),
      ),
      listTileTheme: const ListTileThemeData(minVerticalPadding: 12, minTileHeight: 64),
      chipTheme: base.chipTheme.copyWith(labelStyle: const TextStyle(fontSize: 15, fontWeight: FontWeight.w600)),
      snackBarTheme: const SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        contentTextStyle: TextStyle(fontSize: 17),
      ),
    );
  }

  /// Couleur d'état adaptée au thème (vert / orange / rouge).
  static Color ok(BuildContext context) =>
      Theme.of(context).brightness == Brightness.light ? AppColors.ok : AppColors.okDark;

  static Color warning(BuildContext context) =>
      Theme.of(context).brightness == Brightness.light ? AppColors.warning : AppColors.warningDark;

  static Color danger(BuildContext context) =>
      Theme.of(context).brightness == Brightness.light ? AppColors.danger : AppColors.dangerDark;
}
