import 'package:flutter/material.dart';

/// Charte TbibLmakina.
class AppColors {
  AppColors._();

  static const navy = Color(0xFF0F2A3D);
  static const orange = Color(0xFFF28C28);
}

class AppTheme {
  AppTheme._();

  static ThemeData light() => _base(Brightness.light);

  static ThemeData dark() => _base(Brightness.dark);

  static ThemeData _base(Brightness brightness) {
    final scheme = ColorScheme.fromSeed(
      seedColor: AppColors.navy,
      brightness: brightness,
      primary: brightness == Brightness.light ? AppColors.navy : null,
      secondary: AppColors.orange,
    );
    return ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      appBarTheme: const AppBarTheme(
        backgroundColor: AppColors.navy,
        foregroundColor: Colors.white,
      ),
    );
  }
}
