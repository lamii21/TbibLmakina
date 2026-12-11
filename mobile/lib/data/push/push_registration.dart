import 'dart:async';

import 'package:dio/dio.dart';

import '../local/database.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';

/// Source du jeton de notification du téléphone (FCM sur Android). Les notifications push sont
/// facultatives (ADR 0014) : sans projet Firebase configuré, [NoPushTokenSource] les désactive et l'app
/// fonctionne entièrement sans elles (« Mes OT » se met à jour à chaque synchro).
abstract class PushTokenSource {
  /// `ANDROID` ou `IOS` (`PUT /api/me/push-device`).
  String get platform;

  bool get available;

  /// Jeton actuel, ou null si le téléphone ne peut pas en obtenir (pas de services Google, refus).
  Future<String?> token();

  /// Nouveau jeton émis par le système (réinstallation, renouvellement).
  Stream<String> get tokenRefresh;
}

class NoPushTokenSource implements PushTokenSource {
  const NoPushTokenSource();

  @override
  String get platform => 'ANDROID';

  @override
  bool get available => false;

  @override
  Future<String?> token() async => null;

  @override
  Stream<String> get tokenRefresh => const Stream.empty();
}

/// Déclare le téléphone à l'API pour recevoir « OT affecté » ; jamais bloquant, jamais dans la file :
/// un échec réseau est simplement réessayé à la synchro suivante.
class PushRegistration {
  PushRegistration(this._api, this._db, this._source);

  final ApiClient _api;
  final AppDatabase _db;
  final PushTokenSource _source;
  StreamSubscription<String>? _refresh;

  bool get available => _source.available;

  /// Après la connexion et à chaque démarrage avec une session : envoie le jeton s'il a changé.
  Future<void> register() async {
    if (!_source.available) return;
    _refresh ??= _source.tokenRefresh.listen((token) => unawaited(_send(token)));
    final token = await _source.token();
    if (token == null || token == await _db.readState(SyncKeys.pushToken)) return;
    await _send(token);
  }

  Future<void> _send(String token) async {
    try {
      await _api.put<void>('/me/push-device', data: {'token': token, 'platform': _source.platform});
      await _db.writeState(SyncKeys.pushToken, token);
    } on ApiError {
      // Hors ligne ou session expirée : nouvel essai au prochain démarrage ou à la prochaine connexion.
    } on DioException {
      // Idem.
    }
  }

  /// Avant la déconnexion (le jeton d'accès est encore valable) : ce téléphone ne reçoit plus les OT
  /// du technicien. Hors ligne, l'API retire le jeton à la première erreur d'envoi FCM.
  Future<void> unregister() async {
    await _refresh?.cancel();
    _refresh = null;
    final token = await _db.readState(SyncKeys.pushToken);
    if (token == null) return;
    await _db.writeState(SyncKeys.pushToken, null);
    try {
      await _api.delete<void>('/me/push-device', data: {'token': token});
    } on ApiError {
      // Session déjà expirée : rien à faire.
    } on DioException {
      // Hors ligne.
    }
  }
}
