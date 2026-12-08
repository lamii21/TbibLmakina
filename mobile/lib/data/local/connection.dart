import 'dart:io';

import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

import 'database.dart';
import 'secret_store.dart';

/// Ouvre la base locale chiffrée par SQLCipher (ENF-22). Refuse de démarrer si la bibliothèque chargée
/// n'est pas SQLCipher (Dart peut retomber silencieusement sur le SQLite du système).
Future<AppDatabase> openEncryptedDatabase(SecretStore secrets) async {
  final dir = await getApplicationSupportDirectory();
  final file = File(p.join(dir.path, 'tbiblmakina.db'));
  final key = await databaseKey(secrets);
  return AppDatabase(encryptedExecutor(file, key));
}

QueryExecutor encryptedExecutor(File file, String hexKey) {
  return NativeDatabase.createInBackground(
    file,
    setup: (db) {
      final version = db.select('pragma cipher_version');
      if (version.isEmpty) {
        throw StateError('SQLCipher is not available: the local database would not be encrypted');
      }
      db.execute("pragma key = \"x'$hexKey'\"");
      // Vérifie la clé tout de suite (une mauvaise clé échoue ici, pas à la première requête).
      db.select('select count(*) from sqlite_master');
    },
  );
}
