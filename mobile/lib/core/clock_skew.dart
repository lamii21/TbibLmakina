import 'dart:io';

import 'config.dart';

/// Écart entre l'horloge du téléphone et celle du serveur (ADR 0014, §5).
///
/// À chaque réponse de l'API, l'en-tête `Date` (précision : la seconde) est comparé au milieu de
/// l'aller-retour mesuré sur le téléphone. La moyenne glissante des [window] dernières mesures donne
/// l'écart retenu, qui corrige les horodatages saisis sur le téléphone avant leur envoi.
class ClockSkew {
  ClockSkew({Duration initial = Duration.zero, this.window = 10})
    : _offset = initial;

  final int window;
  final List<int> _samplesMs = [];
  Duration _offset;

  /// Heure serveur − heure téléphone. Positif : le téléphone retarde.
  Duration get offset => _offset;

  /// Vrai si le téléphone est trop décalé : l'API refuserait des horodatages « dans le futur ».
  bool get isSuspicious => _offset.abs() > AppConfig.clockSkewTolerance;

  /// Ajoute une mesure. Renvoie vrai si l'écart retenu a changé.
  bool record({
    required String? dateHeader,
    required DateTime sentAt,
    required DateTime receivedAt,
  }) {
    if (dateHeader == null) return false;
    final DateTime server;
    try {
      server = HttpDate.parse(dateHeader);
    } on FormatException {
      return false;
    } on HttpException {
      return false;
    }
    final roundTrip = receivedAt.difference(sentAt);
    if (roundTrip.isNegative || roundTrip > const Duration(seconds: 30)) {
      return false; // mesure inexploitable (réseau très lent, horloge modifiée pendant la requête)
    }
    final midpoint = sentAt.add(roundTrip ~/ 2);
    _samplesMs.add(server.difference(midpoint.toUtc()).inMilliseconds);
    if (_samplesMs.length > window) _samplesMs.removeAt(0);
    final average = _samplesMs.reduce((a, b) => a + b) ~/ _samplesMs.length;
    final previous = _offset;
    _offset = Duration(milliseconds: average);
    return previous != _offset;
  }

  /// Horodatage saisi sur le téléphone, ramené à l'heure du serveur (UTC).
  DateTime correct(DateTime phoneTime) => phoneTime.toUtc().add(_offset);
}
