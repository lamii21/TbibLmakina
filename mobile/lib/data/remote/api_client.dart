import 'dart:async';

import 'package:dio/dio.dart';

import '../../core/clock_skew.dart';
import '../local/secret_store.dart';
import 'api_error.dart';

/// En-tête qui demande le refresh token dans le corps des réponses, valable 30 jours (ADR 0008).
const mobileClientHeader = {'X-Client': 'mobile'};

typedef Now = DateTime Function();

/// Crée un client dio vers l'API, avec l'en-tête mobile et la mesure de l'écart d'horloge.
Dio createDio(String baseUrl, {required ClockSkew skew, void Function()? onSkewChanged, Now? now,
    HttpClientAdapter? adapter}) {
  final clock = now ?? DateTime.now;
  final dio = Dio(BaseOptions(
    baseUrl: baseUrl,
    connectTimeout: const Duration(seconds: 8),
    sendTimeout: const Duration(seconds: 30),
    receiveTimeout: const Duration(seconds: 30),
    headers: mobileClientHeader,
  ));
  if (adapter != null) dio.httpClientAdapter = adapter;
  void measure(Response<dynamic>? response) {
    if (response == null) return;
    final sentAt = response.requestOptions.extra['sentAt'];
    if (sentAt is! DateTime) return;
    final changed = skew.record(
      dateHeader: response.headers.value('date'),
      sentAt: sentAt,
      receivedAt: clock(),
    );
    if (changed) onSkewChanged?.call();
  }

  dio.interceptors.add(InterceptorsWrapper(
    onRequest: (options, handler) {
      options.extra['sentAt'] = clock();
      handler.next(options);
    },
    onResponse: (response, handler) {
      measure(response);
      handler.next(response);
    },
    onError: (error, handler) {
      measure(error.response);
      handler.next(error);
    },
  ));
  return dio;
}

/// Jetons de la session (ADR 0008, ADR 0014 §4) : access token en mémoire seulement, refresh token de
/// 30 jours dans le Keystore, renouvelé à chaque usage. Un refresh refusé (expiré, révoqué, réutilisé)
/// lève [ApiError.sessionExpired] : l'app redemande la connexion sans toucher à la base locale.
class SessionTokens {
  SessionTokens(this._secrets, this._authDio, {Now? now, this.onExpired}) : _now = now ?? DateTime.now;

  final SecretStore _secrets;
  final Dio _authDio;
  final Now _now;
  void Function()? onExpired;

  String? _access;
  DateTime? _accessExpiresAt;
  Future<void>? _refreshing;

  String? get accessToken => _access;

  Future<bool> hasRefreshToken() async => (await _secrets.read(SecretKeys.refreshToken)) != null;

  /// Enregistre la réponse de `/auth/login` ou `/auth/refresh`.
  Future<void> store(Map<String, dynamic> tokenResponse) async {
    _access = tokenResponse['accessToken'] as String?;
    final expiresIn = (tokenResponse['expiresIn'] as num?)?.toInt() ?? 900;
    _accessExpiresAt = _now().add(Duration(seconds: expiresIn));
    final refresh = tokenResponse['refreshToken'] as String?;
    if (refresh != null) await _secrets.write(SecretKeys.refreshToken, refresh);
  }

  Future<void> ensureAccess() async {
    final expiresAt = _accessExpiresAt;
    if (_access != null && expiresAt != null && expiresAt.isAfter(_now().add(const Duration(seconds: 30)))) {
      return;
    }
    await refresh();
  }

  /// Un seul refresh à la fois : le refresh token est à usage unique (rotation), deux refresh en parallèle
  /// feraient révoquer toute la session (REFRESH_TOKEN_REUSED).
  Future<void> refresh() => _refreshing ??= _doRefresh().whenComplete(() => _refreshing = null);

  Future<void> _doRefresh() async {
    final token = await _secrets.read(SecretKeys.refreshToken);
    if (token == null) {
      _expire();
      throw ApiError(code: ApiError.sessionExpired);
    }
    try {
      final response = await _authDio.post<Map<String, dynamic>>('/auth/refresh', data: {'refreshToken': token});
      await store(response.data!);
    } on DioException catch (e) {
      final status = e.response?.statusCode;
      if (status != null && status >= 400 && status < 500) {
        await _secrets.delete(SecretKeys.refreshToken);
        _expire();
        throw ApiError(code: ApiError.sessionExpired, status: status);
      }
      throw ApiError.fromDio(e);
    }
  }

  void _expire() {
    _access = null;
    _accessExpiresAt = null;
    onExpired?.call();
  }

  /// Déconnexion : oublie les jetons (jamais la base locale ni la file).
  Future<void> clear() async {
    _access = null;
    _accessExpiresAt = null;
    await _secrets.delete(SecretKeys.refreshToken);
  }

  Future<String?> storedRefreshToken() => _secrets.read(SecretKeys.refreshToken);
}

/// Appels authentifiés. Un 401 déclenche un refresh puis un seul nouvel essai ; toute erreur sort en
/// [ApiError] (réseau, RFC 9457 ou session expirée).
class ApiClient {
  ApiClient(this._dio, this.tokens);

  final Dio _dio;
  final SessionTokens tokens;

  Dio get dio => _dio;

  Future<T> get<T>(String path, {Map<String, dynamic>? query}) async =>
      (await _send<T>((auth) => _dio.get<T>(path, queryParameters: query, options: auth))).data as T;

  Future<Response<T>> post<T>(String path, {Object? data, Map<String, dynamic>? query}) =>
      _send<T>((auth) => _dio.post<T>(path, data: data, queryParameters: query, options: auth));

  Future<Response<T>> put<T>(String path, {Object? data}) =>
      _send<T>((auth) => _dio.put<T>(path, data: data, options: auth));

  Future<Response<T>> delete<T>(String path, {Object? data}) =>
      _send<T>((auth) => _dio.delete<T>(path, data: data, options: auth));

  /// Envoi multipart. Le formulaire est reconstruit à chaque essai : un `FormData` déjà envoyé ne peut pas
  /// l'être une seconde fois (nouvel essai après un refresh).
  Future<Response<T>> upload<T>(String path, FormData Function() form, {Map<String, dynamic>? query}) =>
      _send<T>((auth) => _dio.post<T>(path, data: form(), queryParameters: query, options: auth));

  /// Téléchargement d'un fichier : URL signée absolue (MinIO), donc sans jeton ni en-tête de l'API.
  /// Même adaptateur HTTP que l'API (tests, proxy).
  Future<void> download(String url, String savePath) async {
    final plain = Dio(BaseOptions(
      connectTimeout: const Duration(seconds: 8),
      receiveTimeout: const Duration(minutes: 2),
    ))..httpClientAdapter = _dio.httpClientAdapter;
    try {
      await plain.download(url, savePath);
    } on DioException catch (e) {
      throw ApiError.fromDio(e);
    }
  }

  Future<Response<T>> _send<T>(Future<Response<T>> Function(Options auth) call) async {
    await tokens.ensureAccess();
    try {
      return await call(_auth());
    } on DioException catch (e) {
      if (e.response?.statusCode == 401) {
        await tokens.refresh();
        try {
          return await call(_auth());
        } on DioException catch (again) {
          throw ApiError.fromDio(again);
        }
      }
      throw ApiError.fromDio(e);
    }
  }

  Options _auth() => Options(headers: {'Authorization': 'Bearer ${tokens.accessToken}'});
}
