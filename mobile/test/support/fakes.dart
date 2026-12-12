import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';

import 'package:dio/dio.dart';
import 'package:drift/drift.dart' show driftRuntimeOptions;
import 'package:drift/native.dart';
import 'package:tbiblmakina/core/clock_skew.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/local/secret_store.dart';
import 'package:tbiblmakina/data/remote/api_client.dart';

/// Réponse simulée de l'API.
class FakeResponse {
  const FakeResponse(this.status, [this.body, this.headers = const {}]);

  final int status;
  final Object? body;
  final Map<String, String> headers;

  static FakeResponse ok([Object? body]) => FakeResponse(200, body);

  /// Le serveur a traité la requête mais la réponse se perd (réseau coupé au retour).
  static const lost = FakeResponse(-1);

  static FakeResponse problem(int status, String code, {Map<String, Object?> extra = const {}}) =>
      FakeResponse(status, {'code': code, 'status': status, 'detail': code, ...extra});
}

/// Requête reçue par le faux serveur.
class RecordedRequest {
  RecordedRequest(this.method, this.path, this.query, this.data, this.headers);

  final String method;
  final String path;
  final Map<String, dynamic> query;
  final Object? data;
  final Map<String, dynamic> headers;

  Map<String, dynamic> get json => Map<String, dynamic>.from(data! as Map);

  @override
  String toString() => '$method $path';
}

typedef FakeRoute = FakeResponse? Function(RecordedRequest request);

/// Faux serveur pour dio : chaque route renvoie une réponse, `null` pour passer à la suivante ;
/// [offline] simule l'absence de réseau. Ajoute l'en-tête `Date` (écart d'horloge, [serverNow]).
class FakeApi implements HttpClientAdapter {
  FakeApi({this.serverNow});

  final List<FakeRoute> _routes = [];
  final List<RecordedRequest> requests = [];
  bool offline = false;
  DateTime Function()? serverNow;

  /// Aller-retour simulé de chaque requête (ENF-12 : 100 ms).
  Duration latency = Duration.zero;

  /// Requêtes en cours, et le plus grand nombre observé en même temps (envoi en parallèle).
  int inFlight = 0;
  int maxInFlight = 0;

  void on(String method, String path, FakeResponse Function(RecordedRequest r) respond) {
    _routes.add((r) => r.method == method && _matches(path, r.path) ? respond(r) : null);
  }

  void route(FakeRoute route) => _routes.add(route);

  static bool _matches(String pattern, String path) {
    if (!pattern.contains('*')) return pattern == path;
    final regex = RegExp('^${RegExp.escape(pattern).replaceAll(r'\*', '[^/]+')}\$');
    return regex.hasMatch(path);
  }

  List<RecordedRequest> calls(String method, String path) =>
      requests.where((r) => r.method == method && _matches(path, r.path)).toList();

  @override
  Future<ResponseBody> fetch(RequestOptions options, Stream<Uint8List>? requestStream, Future<void>? cancelFuture) async {
    final request = RecordedRequest(options.method, options.uri.path.replaceFirst('/api', ''),
        options.queryParameters, options.data, options.headers);
    requests.add(request);
    // Lit le corps comme un vrai serveur (multipart : libère le fichier envoyé).
    await requestStream?.drain<void>();
    inFlight++;
    if (inFlight > maxInFlight) maxInFlight = inFlight;
    try {
      if (latency > Duration.zero) await Future<void>.delayed(latency);
      return _respond(options, request);
    } finally {
      inFlight--;
    }
  }

  ResponseBody _respond(RequestOptions options, RecordedRequest request) {
    if (offline) {
      throw DioException(requestOptions: options, type: DioExceptionType.connectionError, message: 'offline');
    }
    FakeResponse? response;
    for (final route in _routes.reversed) {
      response = route(request);
      if (response != null) break;
    }
    response ??= FakeResponse.problem(404, 'RESOURCE_NOT_FOUND');
    if (response.status < 0) {
      throw DioException(requestOptions: options, type: DioExceptionType.connectionError, message: 'lost');
    }
    final headers = <String, List<String>>{
      'content-type': ['application/json'],
      if (serverNow != null) 'date': [HttpDate.format(serverNow!())],
      for (final e in response.headers.entries) e.key: [e.value],
    };
    final body = response.body;
    return ResponseBody.fromString(body == null ? '' : jsonEncode(body), response.status, headers: headers);
  }

  @override
  void close({bool force = false}) {}
}

AppDatabase memoryDatabase() {
  driftRuntimeOptions.dontWarnAboutMultipleDatabases = true;
  return AppDatabase(NativeDatabase.memory());
}

/// Client de test complet : dio sur le faux serveur, jetons en mémoire.
class TestClient {
  TestClient({FakeApi? api, ClockSkew? skew, MemorySecretStore? secrets})
    : fake = api ?? FakeApi(),
      skew = skew ?? ClockSkew(),
      secrets = secrets ?? MemorySecretStore() {
    dio = createDio('http://test/api', skew: this.skew, adapter: fake);
    tokens = SessionTokens(this.secrets, dio, onExpired: () => expiredCalls++);
    client = ApiClient(dio, tokens);
  }

  final FakeApi fake;
  final ClockSkew skew;
  final MemorySecretStore secrets;
  late final Dio dio;
  late final SessionTokens tokens;
  late final ApiClient client;
  int expiredCalls = 0;

  /// Session valide : un access token en mémoire et un refresh token dans le Keystore simulé.
  Future<void> signIn() => tokens.store(tokenResponse('access-1', 'refresh-1'));
}

Map<String, dynamic> tokenResponse(String access, String refresh) => {
  'accessToken': access,
  'tokenType': 'Bearer',
  'expiresIn': 900,
  'refreshToken': refresh,
};

Map<String, dynamic> meJson({
  String id = 'u-imane',
  String firstName = 'Imane',
  String lastName = 'Berrada',
  List<String> roles = const ['TECHNICIAN'],
  List<String> permissions = const ['EQUIPMENT_READ', 'METER_READING_CREATE', 'WORK_ORDER_READ_ASSIGNED'],
}) => {
  'id': id,
  'email': '${firstName.toLowerCase()}@atlas-demo.test',
  'firstName': firstName,
  'lastName': lastName,
  'preferredLanguage': 'fr',
  'site': {'id': 'site-cas', 'code': 'CAS', 'name': 'Casablanca'},
  'roles': roles,
  'permissions': permissions,
};
