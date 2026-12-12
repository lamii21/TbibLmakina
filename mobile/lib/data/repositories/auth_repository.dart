import 'dart:convert';

import 'package:dio/dio.dart';

import '../local/database.dart';
import '../local/secret_store.dart';
import '../queue/pending_operation_queue.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';
import '../sync/downloader.dart';

/// Connexion refusée par l'application (pas par l'API).
class LoginRefused implements Exception {
  const LoginRefused.notTechnician() : previousOwner = null, pendingCount = 0, notTechnician = true;

  const LoginRefused.otherOwner(String this.previousOwner, this.pendingCount) : notTechnician = false;

  final bool notTechnician;

  /// Nom du technicien dont les saisies attendent encore l'envoi (ADR 0014 §4).
  final String? previousOwner;
  final int pendingCount;
}

/// Connexion et déconnexion du technicien (ADR 0008, ADR 0014 §4).
///
/// Une base locale appartient à un seul technicien. Un autre compte n'est accepté que si la file est vide :
/// sinon ses opérations partiraient avec le mauvais jeton. La déconnexion et l'expiration de la session
/// oublient les jetons, jamais la base ni la file.
class AuthRepository {
  AuthRepository({
    required this._db,
    required this._queue,
    required this._secrets,
    required this._tokens,
    required this._authDio,
  });

  final AppDatabase _db;
  final PendingOperationQueue _queue;
  final SecretStore _secrets;
  final SessionTokens _tokens;
  final Dio _authDio;

  static const technicianRole = 'TECHNICIAN';

  Future<bool> hasSession() => _tokens.hasRefreshToken();

  Future<String?> lastEmail() => _secrets.read(SecretKeys.lastEmail);

  /// Propriétaire de la base locale (null au premier lancement).
  Future<LocalUser?> owner() async {
    final id = await _db.readState(SyncKeys.ownerUserId);
    if (id == null) return null;
    return (_db.select(_db.localUsers)..where((t) => t.id.equals(id))).getSingleOrNull();
  }

  Future<LocalUser> login(String email, String password, {String deviceLabel = 'Android'}) async {
    final Map<String, dynamic> tokens;
    final Map<String, dynamic> me;
    try {
      final login = await _authDio.post<Map<String, dynamic>>('/auth/login',
          data: {'email': email.trim(), 'password': password, 'deviceLabel': deviceLabel});
      tokens = login.data!;
      final profile = await _authDio.get<Map<String, dynamic>>('/auth/me',
          options: Options(headers: {'Authorization': 'Bearer ${tokens['accessToken']}'}));
      me = profile.data!;
    } on DioException catch (e) {
      throw ApiError.fromDio(e);
    }

    final roles = (me['roles'] as List?)?.cast<String>() ?? const [];
    if (!roles.contains(technicianRole)) {
      await _revoke(tokens);
      throw const LoginRefused.notTechnician();
    }

    final userId = me['id'] as String;
    final ownerId = await _db.readState(SyncKeys.ownerUserId);
    if (ownerId != null && ownerId != userId) {
      final pending = await _queue.count();
      if (pending > 0) {
        // La nouvelle session est révoquée ; le refresh token du technicien précédent reste en place.
        await _revoke(tokens);
        throw LoginRefused.otherOwner(await _db.readState(SyncKeys.ownerName) ?? '', pending);
      }
      await _clearReadCache();
    }

    final user = localUserFromMe(me);
    await _db.transaction(() async {
      await _db.into(_db.localUsers).insertOnConflictUpdate(user);
      await _db.writeState(SyncKeys.ownerUserId, user.id);
      await _db.writeState(SyncKeys.ownerName, '${user.firstName} ${user.lastName}'.trim());
      await _db.writeState(SyncKeys.ownerEmail, user.email);
    });
    await _tokens.store(tokens);
    await _secrets.write(SecretKeys.lastEmail, user.email);
    return user;
  }

  /// Déconnexion volontaire : révoque la session côté serveur si possible, garde la base et la file.
  Future<void> logout() async {
    final refresh = await _tokens.storedRefreshToken();
    await _tokens.clear();
    if (refresh != null) await _revoke({'refreshToken': refresh});
  }

  Future<void> _revoke(Map<String, dynamic> tokens) async {
    try {
      await _authDio.post<void>('/auth/logout', data: {'refreshToken': tokens['refreshToken']});
    } on DioException {
      // Hors ligne : le jeton expirera seul (30 jours) ; l'admin peut aussi révoquer les sessions.
    }
  }

  Future<void> _clearReadCache() => _db.transaction(() async {
    for (final table in _db.readCacheTables) {
      await _db.delete(table).go();
    }
    // Le curseur du flux appartient au technicien précédent : le nouveau repart d'un téléchargement complet.
    for (final key in [SyncKeys.lastSyncAt, SyncKeys.lastSyncError, SyncKeys.transitionsContract,
        SyncKeys.changesCursor]) {
      await _db.writeState(key, null);
    }
  });

  /// Permissions du propriétaire (menu, actions possibles hors ligne).
  static Set<String> permissionsOf(LocalUser user) =>
      (jsonDecode(user.permissionsJson) as List).cast<String>().toSet();
}

/// Extension pratique pour les écrans.
extension LocalUserX on LocalUser {
  String get fullName => '$firstName $lastName'.trim();

  bool can(String permission) => AuthRepository.permissionsOf(this).contains(permission);
}
