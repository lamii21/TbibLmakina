import 'dart:async';

import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/push/push_registration.dart';

import '../support/fakes.dart';

class FakeTokenSource implements PushTokenSource {
  String? current = 'fcm-1';
  final refreshes = StreamController<String>.broadcast();

  @override
  String get platform => 'ANDROID';

  @override
  bool get available => true;

  @override
  Future<String?> token() async => current;

  @override
  Stream<String> get tokenRefresh => refreshes.stream;
}

void main() {
  late TestClient client;
  late AppDatabase db;

  setUp(() async {
    client = TestClient();
    await client.signIn();
    db = memoryDatabase();
    client.fake.on('PUT', '/me/push-device', (_) => const FakeResponse(204));
    client.fake.on('DELETE', '/me/push-device', (_) => const FakeResponse(204));
  });

  tearDown(() => db.close());

  test('without Firebase nothing is sent', () async {
    final push = PushRegistration(client.client, db, const NoPushTokenSource());
    await push.register();
    await push.unregister();
    expect(client.fake.requests, isEmpty);
    expect(push.available, isFalse);
  });

  test('the token is declared once, again when it changes, and removed at logout', () async {
    final source = FakeTokenSource();
    final push = PushRegistration(client.client, db, source);
    await push.register();
    await push.register();
    expect(client.fake.calls('PUT', '/me/push-device').single.json, {'token': 'fcm-1', 'platform': 'ANDROID'});

    source.refreshes.add('fcm-2');
    await pumpEventQueue();
    expect(client.fake.calls('PUT', '/me/push-device').last.json['token'], 'fcm-2');
    expect(await db.readState(SyncKeys.pushToken), 'fcm-2');

    await push.unregister();
    expect(client.fake.calls('DELETE', '/me/push-device').single.json, {'token': 'fcm-2'});
    expect(await db.readState(SyncKeys.pushToken), isNull);
  });

  test('offline: no error, the token is sent at the next start', () async {
    final push = PushRegistration(client.client, db, FakeTokenSource());
    client.fake.offline = true;
    await push.register();
    expect(await db.readState(SyncKeys.pushToken), isNull);
    client.fake.offline = false;
    await push.register();
    expect(await db.readState(SyncKeys.pushToken), 'fcm-1');
  });
}
