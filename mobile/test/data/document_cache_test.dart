import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/repositories/document_cache.dart';

import '../support/fakes.dart';

void main() {
  late AppDatabase db;
  late TestClient client;
  late Directory dir;
  var now = DateTime.utc(2026, 12, 8, 8);

  Future<EquipmentDocument> addDocument(String id) async {
    await db.into(db.equipmentDocuments).insert(EquipmentDocumentsCompanion.insert(
      id: id,
      equipmentId: 'e1',
      title: 'Notice $id',
      fileName: '$id.pdf',
      contentType: 'application/pdf',
      sizeBytes: 100,
    ));
    return (db.select(db.equipmentDocuments)..where((t) => t.id.equals(id))).getSingle();
  }

  Future<EquipmentDocument> reload(String id) =>
      (db.select(db.equipmentDocuments)..where((t) => t.id.equals(id))).getSingle();

  setUp(() async {
    now = DateTime.utc(2026, 12, 8, 8);
    db = memoryDatabase();
    client = TestClient();
    await client.signIn();
    dir = Directory.systemTemp.createTempSync('tbl-docs-');
    client.fake.on('GET', '/equipment/e1/documents/*/url', (r) {
      final id = r.path.split('/')[4];
      return FakeResponse.ok({'url': 'http://minio.test:9000/documents/$id', 'expiresAt': '2026-12-08T08:10:00Z'});
    });
    // Fichier de 60 octets environ (corps JSON d'une chaîne).
    client.fake.on('GET', '/documents/*', (_) => FakeResponse.ok('%PDF-1.7 ${'x' * 48}'));
  });

  tearDown(() async {
    await db.close();
    try {
      dir.deleteSync(recursive: true);
    } on FileSystemException {
      // fichier encore ouvert sous Windows : le dossier temporaire sera nettoyé plus tard
    }
  });

  DocumentCache cache({int maxBytes = 1000}) =>
      DocumentCache(db, client.client, () async => dir, maxBytes: maxBytes, now: () => now);

  test('first opening downloads through a signed URL; the next one works offline', () async {
    final doc = await addDocument('d1');

    final path = await cache().open(doc);

    expect(File(path).existsSync(), isTrue);
    expect(client.fake.calls('GET', '/documents/d1').single.headers['Authorization'], isNull,
        reason: 'the signed URL carries its own authorisation');
    final cached = await reload('d1');
    expect(cached.localPath, path);
    expect(cached.lastOpenedAt, now);

    client.fake.offline = true;
    now = now.add(const Duration(hours: 1));
    expect(await cache().open(cached), path);
    expect((await reload('d1')).lastOpenedAt, now);
  });

  test('a document never opened is not available offline', () async {
    final doc = await addDocument('d1');
    client.fake.offline = true;
    await expectLater(cache().open(doc), throwsA(isA<DocumentUnavailableOffline>()));
  });

  test('over the size limit, the least recently opened files are removed', () async {
    final small = cache(maxBytes: 130); // place pour deux fichiers d'environ 60 octets
    for (final id in ['d1', 'd2', 'd3']) {
      await small.open(await addDocument(id));
      now = now.add(const Duration(minutes: 1));
    }

    expect((await reload('d1')).localPath, isNull, reason: 'oldest, evicted');
    expect((await reload('d2')).localPath, isNotNull);
    expect((await reload('d3')).localPath, isNotNull);
    expect(File('${dir.path}/d1.pdf').existsSync(), isFalse);
  });
}
