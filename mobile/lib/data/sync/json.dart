/// Lecture tolérante des réponses JSON de l'API.
DateTime? parseDate(Object? value) => value is String ? DateTime.tryParse(value)?.toUtc() : null;

double? parseNum(Object? value) => switch (value) {
  num n => n.toDouble(),
  String s => double.tryParse(s),
  _ => null,
};

String? idOf(Object? ref) => ref is Map ? ref['id'] as String? : null;

Map<String, dynamic> asMap(Object? value) => value is Map ? Map<String, dynamic>.from(value) : <String, dynamic>{};

List<Map<String, dynamic>> asList(Object? value) =>
    value is List ? value.whereType<Map>().map((m) => Map<String, dynamic>.from(m)).toList() : const [];

/// Exécute [action] sur chaque élément, [limit] à la fois.
Future<void> forEachLimited<T>(Iterable<T> items, int limit, Future<void> Function(T item) action) async {
  final iterator = items.iterator;
  Future<void> worker() async {
    while (true) {
      T item;
      if (!iterator.moveNext()) return;
      item = iterator.current;
      await action(item);
    }
  }

  await Future.wait(List.generate(limit, (_) => worker()));
}

/// Liste d'identifiants (UUID en texte) ; vide si absente.
List<String> asStrings(Object? value) => value is List ? value.whereType<String>().toList() : const [];
