import 'dart:io';

import 'package:drift/drift.dart';
import 'package:path/path.dart' as p;

import '../local/database.dart';
import '../remote/api_client.dart';
import '../remote/api_error.dart';

/// Document absent du cache et pas de réseau pour le télécharger.
class DocumentUnavailableOffline implements Exception {
  const DocumentUnavailableOffline();
}

/// Entrée du cache pour le calcul d'éviction.
class CachedFile {
  const CachedFile(this.id, this.sizeBytes, this.lastOpenedAt);

  final String id;
  final int sizeBytes;
  final DateTime? lastOpenedAt;
}

/// Fichiers à retirer pour revenir sous [maxBytes] : les moins récemment ouverts d'abord, jamais [keepId]
/// (le document qu'on vient d'ouvrir, même s'il dépasse seul la limite).
List<String> documentsToEvict(List<CachedFile> cached, int maxBytes, {String? keepId}) {
  var total = cached.fold<int>(0, (sum, f) => sum + f.sizeBytes);
  if (total <= maxBytes) return const [];
  final candidates = cached.where((f) => f.id != keepId).toList()
    ..sort((a, b) {
      final ta = a.lastOpenedAt;
      final tb = b.lastOpenedAt;
      if (ta == null || tb == null) return ta == null ? (tb == null ? 0 : -1) : 1;
      return ta.compareTo(tb);
    });
  final evicted = <String>[];
  for (final f in candidates) {
    if (total <= maxBytes) break;
    evicted.add(f.id);
    total -= f.sizeBytes;
  }
  return evicted;
}

/// Cache des documents techniques (EF-41) : téléchargés à la première ouverture, consultables ensuite
/// hors ligne ; taille limitée (200 Mo par défaut, ADR 0014 §3), éviction des moins récemment ouverts.
class DocumentCache {
  DocumentCache(this._db, this._api, this._directory, {required this.maxBytes, DateTime Function()? now})
    : _now = now ?? DateTime.now;

  final AppDatabase _db;
  final ApiClient _api;
  final Future<Directory> Function() _directory;
  final int maxBytes;
  final DateTime Function() _now;

  /// Chemin local du document, téléchargé si besoin.
  Future<String> open(EquipmentDocument doc) async {
    final cachedPath = doc.localPath;
    if (cachedPath != null && File(cachedPath).existsSync()) {
      await _touch(doc.id, cachedPath);
      return cachedPath;
    }
    final dir = await _directory();
    final target = p.join(dir.path, '${doc.id}${p.extension(doc.fileName)}');
    try {
      final signed = await _api.get<Map<String, dynamic>>('/equipment/${doc.equipmentId}/documents/${doc.id}/url');
      await _api.download(signed['url'] as String, target);
    } on ApiError catch (e) {
      if (e.isNetwork) throw const DocumentUnavailableOffline();
      rethrow;
    }
    await _touch(doc.id, target);
    await evict(keepId: doc.id);
    return target;
  }

  Future<void> _touch(String id, String path) =>
      (_db.update(_db.equipmentDocuments)..where((t) => t.id.equals(id))).write(EquipmentDocumentsCompanion(
        localPath: Value(path),
        lastOpenedAt: Value(_now().toUtc()),
      ));

  Future<void> evict({String? keepId}) async {
    final cached = await (_db.select(_db.equipmentDocuments)..where((t) => t.localPath.isNotNull())).get();
    final files = [
      for (final d in cached)
        CachedFile(d.id, File(d.localPath!).existsSync() ? File(d.localPath!).lengthSync() : 0, d.lastOpenedAt),
    ];
    for (final id in documentsToEvict(files, maxBytes, keepId: keepId)) {
      final doc = cached.firstWhere((d) => d.id == id);
      final file = File(doc.localPath!);
      if (file.existsSync()) file.deleteSync();
      await (_db.update(_db.equipmentDocuments)..where((t) => t.id.equals(id)))
          .write(const EquipmentDocumentsCompanion(localPath: Value(null)));
    }
  }
}
