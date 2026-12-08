import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/clock_skew.dart';
import 'package:tbiblmakina/core/qr.dart';
import 'package:tbiblmakina/core/time.dart';

void main() {
  group('ClockSkew (correction A, ADR 0014 §5)', () {
    final sent = DateTime.utc(2026, 12, 8, 10, 0, 0);

    test('measures the offset at the middle of the round trip', () {
      final skew = ClockSkew();
      // Le serveur a 2 min d'avance ; aller-retour de 2 s, milieu à 10:00:01.
      final changed = skew.record(
        dateHeader: HttpDate.format(DateTime.utc(2026, 12, 8, 10, 2, 1)),
        sentAt: sent,
        receivedAt: sent.add(const Duration(seconds: 2)),
      );
      expect(changed, isTrue);
      expect(skew.offset, const Duration(minutes: 2));
      expect(skew.isSuspicious, isFalse);
    });

    test('keeps a moving average over the last samples', () {
      final skew = ClockSkew(window: 3);
      for (final seconds in [10, 20, 30, 40]) {
        skew.record(
          dateHeader: HttpDate.format(sent.add(Duration(seconds: seconds))),
          sentAt: sent,
          receivedAt: sent,
        );
      }
      expect(skew.offset, const Duration(seconds: 30)); // (20 + 30 + 40) / 3
    });

    test('ignores unusable measures', () {
      final skew = ClockSkew(initial: const Duration(seconds: 5));
      expect(skew.record(dateHeader: null, sentAt: sent, receivedAt: sent), isFalse);
      expect(skew.record(dateHeader: 'garbage', sentAt: sent, receivedAt: sent), isFalse);
      expect(
        skew.record(
          dateHeader: HttpDate.format(sent),
          sentAt: sent,
          receivedAt: sent.add(const Duration(minutes: 1)), // aller-retour trop long
        ),
        isFalse,
      );
      expect(skew.offset, const Duration(seconds: 5));
    });

    test('corrects phone timestamps and flags a drift over 5 minutes', () {
      final skew = ClockSkew();
      skew.record(
        dateHeader: HttpDate.format(sent.subtract(const Duration(minutes: 7))),
        sentAt: sent,
        receivedAt: sent,
      );
      expect(skew.isSuspicious, isTrue);
      expect(skew.correct(DateTime.utc(2026, 12, 8, 9, 0)), DateTime.utc(2026, 12, 8, 8, 53));
    });
  });

  group('qrTokenFrom (ADR 0006)', () {
    test('extracts the token from the portal URL, whatever the host', () {
      expect(qrTokenFrom('http://192.168.1.20:3000/q/AbCdEf123456_-xyz'), 'AbCdEf123456_-xyz');
      expect(qrTokenFrom('https://gmao.example/portal/q/AbCdEf123456'), 'AbCdEf123456');
    });

    test('accepts a bare token typed by hand', () {
      expect(qrTokenFrom('  AbCdEf123456  '), 'AbCdEf123456');
    });

    test('rejects foreign content', () {
      expect(qrTokenFrom(''), isNull);
      expect(qrTokenFrom('https://example.com/products/42'), isNull);
      expect(qrTokenFrom('hello world'), isNull);
      expect(qrTokenFrom('short'), isNull);
    });
  });

  group('factory time', () {
    test('formats with Latin digits', () {
      expect(formatNumber(12), '12');
      expect(formatNumber(2.5), '2.5');
      expect(formatNumber(null), '');
      expect(formatDateTime(DateTime.utc(2026, 12, 8, 12)), matches(RegExp(r'^08/12/2026 \d\d:00$')));
    });

    test('end of the factory day is after now and within 24 hours', () {
      final now = DateTime.utc(2026, 12, 8, 10);
      final end = endOfFactoryDay(now);
      expect(end.isAfter(now), isTrue);
      expect(end.difference(now) <= const Duration(hours: 24), isTrue);
    });
  });
}
