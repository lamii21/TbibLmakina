/// Extrait le jeton d'un QR code d'équipement (ADR 0006) : le QR contient `PORTAL_BASE_URL/q/<qrToken>`.
/// L'adresse du PC change selon le réseau Wi-Fi : seul le chemin `/q/<jeton>` compte. Un jeton seul
/// (saisi à la main) est aussi accepté. Renvoie null si le contenu n'est pas un QR TbibLmakina.
String? qrTokenFrom(String raw) {
  final text = raw.trim();
  if (text.isEmpty) return null;
  final uri = Uri.tryParse(text);
  if (uri != null && uri.pathSegments.length >= 2) {
    final segments = uri.pathSegments.where((s) => s.isNotEmpty).toList();
    final index = segments.lastIndexOf('q');
    if (index >= 0 && index + 1 < segments.length) {
      return _valid(segments[index + 1]);
    }
    return null;
  }
  if (text.contains('/') || text.contains(' ')) return null;
  return _valid(text);
}

String? _valid(String token) =>
    RegExp(r'^[A-Za-z0-9_-]{8,64}$').hasMatch(token) ? token : null;
