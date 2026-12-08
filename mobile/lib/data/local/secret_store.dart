import 'dart:math';

import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Secrets du téléphone (Keystore Android) : refresh token et clé de la base SQLCipher (ADR 0014).
abstract class SecretStore {
  Future<String?> read(String key);

  Future<void> write(String key, String value);

  Future<void> delete(String key);
}

class SecureSecretStore implements SecretStore {
  SecureSecretStore([FlutterSecureStorage? storage]) : _storage = storage ?? const FlutterSecureStorage();

  final FlutterSecureStorage _storage;

  @override
  Future<String?> read(String key) => _storage.read(key: key);

  @override
  Future<void> write(String key, String value) => _storage.write(key: key, value: value);

  @override
  Future<void> delete(String key) => _storage.delete(key: key);
}

/// Pour les tests.
class MemorySecretStore implements SecretStore {
  final Map<String, String> values = {};

  @override
  Future<String?> read(String key) async => values[key];

  @override
  Future<void> write(String key, String value) async => values[key] = value;

  @override
  Future<void> delete(String key) async => values.remove(key);
}

class SecretKeys {
  SecretKeys._();

  static const refreshToken = 'refresh_token';
  static const databaseKey = 'database_key';
  static const lastEmail = 'last_email';
}

/// Clé SQLCipher de 256 bits, créée au premier lancement et gardée dans le Keystore.
Future<String> databaseKey(SecretStore store) async {
  final existing = await store.read(SecretKeys.databaseKey);
  if (existing != null && existing.length == 64) return existing;
  final random = Random.secure();
  final key = List.generate(32, (_) => random.nextInt(256)).map((b) => b.toRadixString(16).padLeft(2, '0')).join();
  await store.write(SecretKeys.databaseKey, key);
  return key;
}
