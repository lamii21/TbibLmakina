import 'package:flutter/material.dart';

import '../theme.dart';

class SplashScreen extends StatelessWidget {
  const SplashScreen({super.key});

  @override
  Widget build(BuildContext context) => const Scaffold(
    body: Center(child: Icon(Icons.monitor_heart_outlined, size: 96, color: AppColors.orange)),
  );
}
