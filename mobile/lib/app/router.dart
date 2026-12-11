import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../ui/equipment/equipment_screen.dart';
import '../ui/home/home_screen.dart';
import '../ui/login/login_screen.dart';
import '../ui/scan/scan_screen.dart';
import '../ui/settings/settings_screen.dart';
import '../ui/splash_screen.dart';
import '../ui/sync/sync_screen.dart';
import '../ui/work_orders/work_order_screen.dart';
import '../ui/work_requests/work_request_screen.dart';
import 'providers.dart';

class Routes {
  Routes._();

  static const splash = '/splash';
  static const login = '/login';
  static const home = '/';
  static const sync = '/sync';
  static const scan = '/scan';
  static const settings = '/settings';

  static String equipment(String id) => '/equipment/$id';

  static String workOrder(String id) => '/work-orders/$id';

  static String newWorkRequest(String equipmentId) => '/equipment/$equipmentId/work-request';
}

/// Écran à afficher selon la session : connexion, chargement ou écran demandé.
String? sessionRedirect(Session session, String location) {
  return switch (session) {
    SessionLoading() => location == Routes.splash ? null : Routes.splash,
    SignedOut() => location == Routes.login ? null : Routes.login,
    SignedIn() => (location == Routes.login || location == Routes.splash) ? Routes.home : null,
  };
}

final routerProvider = Provider<GoRouter>((ref) {
  final session = ValueNotifier<Session>(ref.read(sessionProvider));
  ref.listen(sessionProvider, (_, next) => session.value = next);
  final router = GoRouter(
    initialLocation: Routes.home,
    refreshListenable: session,
    redirect: (context, state) => sessionRedirect(session.value, state.matchedLocation),
    routes: [
      GoRoute(path: Routes.splash, builder: (_, _) => const SplashScreen()),
      GoRoute(path: Routes.login, builder: (_, _) => const LoginScreen()),
      GoRoute(path: Routes.home, builder: (_, _) => const HomeScreen()),
      GoRoute(path: Routes.sync, builder: (_, _) => const SyncScreen()),
      GoRoute(path: Routes.scan, builder: (_, _) => const ScanScreen()),
      GoRoute(path: Routes.settings, builder: (_, _) => const SettingsScreen()),
      GoRoute(
        path: '/equipment/:id',
        builder: (_, state) => EquipmentScreen(equipmentId: state.pathParameters['id']!),
      ),
      GoRoute(
        path: '/equipment/:id/work-request',
        builder: (_, state) => WorkRequestScreen(equipmentId: state.pathParameters['id']!),
      ),
      GoRoute(
        path: '/work-orders/:id',
        builder: (_, state) => WorkOrderScreen(workOrderId: state.pathParameters['id']!),
      ),
    ],
  );
  ref.onDispose(() {
    router.dispose();
    session.dispose();
  });
  return router;
});
