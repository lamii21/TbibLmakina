import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'app/app.dart';
import 'app/providers.dart';
import 'core/clock_skew.dart';
import 'core/time.dart';
import 'data/local/connection.dart';
import 'data/local/database.dart';
import 'data/local/secret_store.dart';
import 'data/repositories/settings_repository.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  initTimeZones();
  final secrets = SecureSecretStore();
  final db = await openEncryptedDatabase(secrets);
  final offsetMs = int.tryParse(await db.readState(SyncKeys.clockOffsetMs) ?? '');
  final settingsRepository = SettingsRepository();
  final settings = await settingsRepository.load();
  runApp(ProviderScope(
    overrides: [
      databaseProvider.overrideWithValue(db),
      secretStoreProvider.overrideWithValue(secrets),
      clockSkewProvider.overrideWithValue(ClockSkew(initial: Duration(milliseconds: offsetMs ?? 0))),
      settingsRepositoryProvider.overrideWithValue(settingsRepository),
      initialSettingsProvider.overrideWithValue(settings),
    ],
    child: const TbibLmakinaApp(),
  ));
}
