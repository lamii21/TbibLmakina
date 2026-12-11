import 'package:intl/intl.dart';
import 'package:timezone/data/latest.dart' as tzdata;
import 'package:timezone/timezone.dart' as tz;

import 'config.dart';

bool _initialized = false;

/// Charge la base tz embarquée (une fois). À appeler au démarrage et dans les tests qui formatent des heures.
void initTimeZones() {
  if (_initialized) return;
  tzdata.initializeTimeZones();
  _initialized = true;
}

tz.Location get factoryZone {
  initTimeZones();
  return tz.getLocation(AppConfig.timeZone);
}

/// Heure de l'usine (Africa/Casablanca), quel que soit le fuseau du téléphone, comme le web.
tz.TZDateTime inFactoryZone(DateTime instant) => tz.TZDateTime.from(instant.toUtc(), factoryZone);

/// Fin de la journée en cours dans le fuseau de l'usine (instant UTC).
DateTime endOfFactoryDay(DateTime now) {
  final local = inFactoryZone(now);
  return tz.TZDateTime(factoryZone, local.year, local.month, local.day + 1).toUtc();
}

// Les formats n'utilisent que des chiffres : la locale en_US (toujours chargée) garde les chiffres latins,
// y compris en arabe (codes, heures et quantités lisibles par tous).
final _date = DateFormat('dd/MM/yyyy', 'en_US');
final _time = DateFormat('HH:mm', 'en_US');
final _dateTime = DateFormat('dd/MM/yyyy HH:mm', 'en_US');

String formatDate(DateTime? instant) => instant == null ? '' : _date.format(inFactoryZone(instant));

String formatTime(DateTime? instant) => instant == null ? '' : _time.format(inFactoryZone(instant));

String formatDateTime(DateTime? instant) => instant == null ? '' : _dateTime.format(inFactoryZone(instant));

/// Quantité ou valeur de compteur : chiffres latins, décimales seulement si nécessaires.
String formatNumber(num? value) {
  if (value == null) return '';
  final rounded = value.toDouble();
  if (rounded == rounded.roundToDouble()) return rounded.toInt().toString();
  return rounded.toStringAsFixed(rounded.abs() < 10 ? 2 : 1).replaceFirst(RegExp(r'0+$'), '');
}

/// Instant UTC d'une heure de l'usine (sélecteur d'heure), le même jour que [reference] dans le fuseau de l'usine.
DateTime factoryTime(DateTime reference, int hour, int minute) {
  final day = inFactoryZone(reference);
  final local = tz.TZDateTime(factoryZone, day.year, day.month, day.day, hour, minute);
  return DateTime.fromMillisecondsSinceEpoch(local.millisecondsSinceEpoch, isUtc: true);
}

/// Durée d'un chronomètre : HH:MM:SS (chiffres latins).
String formatElapsed(Duration d) {
  final s = d.isNegative ? Duration.zero : d;
  String two(int v) => v.toString().padLeft(2, '0');
  return '${two(s.inHours)}:${two(s.inMinutes.remainder(60))}:${two(s.inSeconds.remainder(60))}';
}
