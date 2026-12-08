/// Configuration de build (`--dart-define`).
///
/// - `API_BASE_URL` : par défaut `http://localhost:3000/api`, pour un téléphone branché en USB avec
///   `adb reverse tcp:3000 tcp:3000` ; `http://10.0.2.2:3000/api` pour l'émulateur Android.
/// - `DOCUMENT_CACHE_MB` : taille maximale du cache des documents (200 Mo par défaut, ADR 0014).
class AppConfig {
  AppConfig._();

  static const apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://localhost:3000/api',
  );

  static const documentCacheBytes =
      int.fromEnvironment('DOCUMENT_CACHE_MB', defaultValue: 200) * 1024 * 1024;

  /// Fuseau d'affichage des heures, comme le web (`APP_TIME_ZONE`).
  static const timeZone = 'Africa/Casablanca';

  /// Écart d'horloge toléré par l'API (ADR 0009) : au-delà, l'app avertit le technicien.
  static const clockSkewTolerance = Duration(minutes: 5);
}
