import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/local/secret_store.dart';
import 'package:tbiblmakina/data/queue/pending_operation_queue.dart';
import 'package:tbiblmakina/data/remote/api_error.dart';
import 'package:tbiblmakina/data/repositories/auth_repository.dart';

import '../support/fakes.dart';

void main() {
  late AppDatabase db;
  late PendingOperationQueue queue;
  late TestClient client;
  late AuthRepository auth;

  void serverAccepts(Map<String, dynamic> me, {String refresh = 'refresh-new'}) {
    client.fake.on('POST', '/auth/login', (_) => FakeResponse.ok(tokenResponse('access-new', refresh)));
    client.fake.on('GET', '/auth/me', (_) => FakeResponse.ok(me));
    client.fake.on('POST', '/auth/logout', (_) => const FakeResponse(204));
  }

  setUp(() {
    db = memoryDatabase();
    queue = PendingOperationQueue(db);
    client = TestClient();
    auth = AuthRepository(db: db, queue: queue, secrets: client.secrets, tokens: client.tokens, authDio: client.dio);
  });

  tearDown(() => db.close());

  test('a technician logs in: mobile header, tokens stored, owner recorded', () async {
    serverAccepts(meJson());

    final user = await auth.login('imane@atlas-demo.test', 'Demo@2026!');

    expect(user.fullName, 'Imane Berrada');
    final login = client.fake.calls('POST', '/auth/login').single;
    expect(login.headers['X-Client'], 'mobile');
    expect(login.json['deviceLabel'], isNotNull);
    expect(client.fake.calls('GET', '/auth/me').single.headers['Authorization'], 'Bearer access-new');
    expect(await client.secrets.read(SecretKeys.refreshToken), 'refresh-new');
    expect(client.tokens.accessToken, 'access-new');
    expect(await db.readState(SyncKeys.ownerUserId), 'u-imane');
    expect((await auth.owner())?.email, user.email);
  });

  test('wrong password: the API error is surfaced, nothing is stored', () async {
    client.fake.on('POST', '/auth/login', (_) => FakeResponse.problem(401, 'INVALID_CREDENTIALS'));

    await expectLater(auth.login('imane@atlas-demo.test', 'bad'),
        throwsA(isA<ApiError>().having((e) => e.code, 'code', 'INVALID_CREDENTIALS')));
    expect(await db.readState(SyncKeys.ownerUserId), isNull);
    expect(await client.secrets.read(SecretKeys.refreshToken), isNull);
  });

  test('a non-technician account is refused and its new session revoked', () async {
    serverAccepts(meJson(id: 'u-resp', roles: ['MAINTENANCE_MANAGER']));

    await expectLater(auth.login('resp@atlas-demo.test', 'x'), throwsA(isA<LoginRefused>().having((e) => e.notTechnician, 'notTechnician', isTrue)));
    expect(client.fake.calls('POST', '/auth/logout').single.json['refreshToken'], 'refresh-new');
    expect(await client.secrets.read(SecretKeys.refreshToken), isNull);
  });

  test('another technician is refused while the previous one has pending operations (ADR 0014 §4)', () async {
    serverAccepts(meJson());
    await auth.login('imane@atlas-demo.test', 'x');
    await queue.enqueue(type: 'METER_READING_CREATE', entityType: 'MeterReading', entityId: 'r1', groupId: 'meter:m1', payload: {});
    await queue.enqueue(type: 'METER_READING_CREATE', entityType: 'MeterReading', entityId: 'r2', groupId: 'meter:m1', payload: {});
    await client.tokens.clear();
    await client.secrets.write(SecretKeys.refreshToken, 'refresh-imane');
    serverAccepts(meJson(id: 'u-karim', firstName: 'Karim', lastName: 'Alaoui'), refresh: 'refresh-karim');

    final refused = auth.login('karim@atlas-demo.test', 'x');

    await expectLater(
      refused,
      throwsA(isA<LoginRefused>()
          .having((e) => e.previousOwner, 'previousOwner', 'Imane Berrada')
          .having((e) => e.pendingCount, 'pendingCount', 2)),
    );
    expect(client.fake.calls('POST', '/auth/logout').last.json['refreshToken'], 'refresh-karim');
    expect(await client.secrets.read(SecretKeys.refreshToken), 'refresh-imane', reason: "Imane's session is kept");
    expect(await queue.count(), 2);
    expect(await db.readState(SyncKeys.ownerUserId), 'u-imane');
  });

  test('another technician takes an empty phone: the read cache is cleared, never the queue', () async {
    serverAccepts(meJson());
    await auth.login('imane@atlas-demo.test', 'x');
    await db.into(db.equipmentItems).insert(EquipmentItemsCompanion.insert(id: 'e1', code: 'CAS-TRN-03', name: 'Tour', status: 'RUNNING'));
    serverAccepts(meJson(id: 'u-karim', firstName: 'Karim', lastName: 'Alaoui'));

    final karim = await auth.login('karim@atlas-demo.test', 'x');

    expect(karim.id, 'u-karim');
    expect(await db.select(db.equipmentItems).get(), isEmpty);
    expect(await db.readState(SyncKeys.ownerName), 'Karim Alaoui');
  });

  test('logout forgets the tokens and keeps the database and the queue', () async {
    serverAccepts(meJson());
    await auth.login('imane@atlas-demo.test', 'x');
    await queue.enqueue(type: 'X', entityType: 'T', entityId: '1', groupId: 'g', payload: {});

    await auth.logout();

    expect(await client.secrets.read(SecretKeys.refreshToken), isNull);
    expect(client.fake.calls('POST', '/auth/logout').last.json['refreshToken'], 'refresh-new');
    expect(await queue.count(), 1);
    expect(await auth.owner(), isNotNull);
  });

  test('logout offline still forgets the tokens', () async {
    serverAccepts(meJson());
    await auth.login('imane@atlas-demo.test', 'x');
    client.fake.offline = true;
    await auth.logout();
    expect(await auth.hasSession(), isFalse);
  });
}
