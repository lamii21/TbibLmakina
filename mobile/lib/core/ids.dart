import 'package:uuid/uuid.dart';

const _uuid = Uuid();

/// Identifiant UUID v7 généré sur le téléphone (ENF-01, ADR 0002) : l'API l'accepte tel quel,
/// ce qui rend chaque création rejouable sans doublon.
String newId() => _uuid.v7();
