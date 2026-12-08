import 'package:dio/dio.dart';

/// Erreur d'API au format RFC 9457 (`code`, `detail`, propriétés : `reason`, `quantityAvailable`…),
/// ou erreur réseau (pas de réponse : [isNetwork]).
class ApiError implements Exception {
  ApiError({required this.code, this.status, this.message, Map<String, dynamic>? details})
    : details = details ?? const {};

  /// Clé stable de `ErrorCodes` côté API, `NETWORK` sans réponse, `SESSION_EXPIRED` après un refresh refusé.
  final String code;
  final int? status;
  final String? message;
  final Map<String, dynamic> details;

  static const network = 'NETWORK';
  static const sessionExpired = 'SESSION_EXPIRED';

  bool get isNetwork => code == network;

  bool get isSessionExpired => code == sessionExpired;

  /// À réessayer plus tard sans rien changer : pas de réseau, délai dépassé, panne du serveur.
  bool get isTransient => isNetwork || (status != null && status! >= 500);

  String? get reason => details['reason'] as String?;

  factory ApiError.fromDio(DioException e) {
    final response = e.response;
    if (response == null) {
      return ApiError(code: network, message: e.message);
    }
    final data = response.data;
    if (data is Map) {
      final map = Map<String, dynamic>.from(data);
      return ApiError(
        code: (map['code'] as String?) ?? 'HTTP_${response.statusCode}',
        status: response.statusCode,
        message: (map['detail'] ?? map['title']) as String?,
        details: map,
      );
    }
    return ApiError(code: 'HTTP_${response.statusCode}', status: response.statusCode);
  }

  @override
  String toString() => 'ApiError($code, $status, $message)';
}
