import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/data/local/database.dart';
import 'package:tbiblmakina/data/repositories/document_cache.dart';
import 'package:tbiblmakina/data/repositories/work_order_repository.dart';

WorkOrder wo(String number, {String priority = 'MEDIUM', String status = 'PLANNED', DateTime? planned}) => WorkOrder(
  id: number,
  number: number,
  title: number,
  type: 'CORRECTIVE',
  priority: priority,
  status: status,
  equipmentId: 'e',
  equipmentCode: 'E',
  equipmentName: 'E',
  plannedStart: planned,
  assigneesJson: '[]',
  lotoRequired: false,
  lotoCompleted: false,
  allowedTransitionsJson: '[]',
  tasksTotal: 0,
  tasksDone: 0,
);

void main() {
  group('Mes OT du jour', () {
    // Midi UTC : loin des changements de jour, quel que soit le décalage de Casablanca.
    final now = DateTime.utc(2026, 12, 8, 12);
    final morning = DateTime.utc(2026, 12, 8, 9);
    final afternoon = DateTime.utc(2026, 12, 8, 15);
    final yesterday = DateTime.utc(2026, 12, 7, 12);
    final tomorrow = DateTime.utc(2026, 12, 9, 12);

    test('sorted by priority, then planned date (undated last), then number', () {
      final grouped = groupMyWorkOrders([
        wo('OT-5', priority: 'LOW', planned: morning),
        wo('OT-4', priority: 'HIGH'),
        wo('OT-3', priority: 'HIGH', planned: afternoon),
        wo('OT-2', priority: 'HIGH', planned: morning),
        wo('OT-1', priority: 'CRITICAL', planned: afternoon),
      ], now);
      expect(grouped.today.map((w) => w.number), ['OT-1', 'OT-2', 'OT-3', 'OT-4', 'OT-5']);
    });

    test('sections: today (late and in progress included), upcoming, done', () {
      final grouped = groupMyWorkOrders([
        wo('late', planned: yesterday),
        wo('tomorrow', planned: tomorrow),
        wo('started-tomorrow', status: 'IN_PROGRESS', planned: tomorrow),
        wo('waiting', status: 'WAITING_PARTS', planned: tomorrow),
        wo('done', status: 'DONE', planned: morning),
      ], now);
      expect(grouped.today.map((w) => w.number), containsAll(['late', 'started-tomorrow', 'waiting']));
      expect(grouped.upcoming.map((w) => w.number), ['tomorrow']);
      expect(grouped.done.map((w) => w.number), ['done']);
    });
  });

  group('document cache eviction (200 MB, least recently opened first)', () {
    final t0 = DateTime.utc(2026, 12, 1);

    test('nothing to evict under the limit', () {
      expect(documentsToEvict([CachedFile('a', 50, t0), CachedFile('b', 40, t0)], 100), isEmpty);
    });

    test('evicts the least recently opened until under the limit', () {
      final files = [
        CachedFile('recent', 60, t0.add(const Duration(days: 3))),
        CachedFile('old', 60, t0),
        CachedFile('middle', 60, t0.add(const Duration(days: 1))),
      ];
      expect(documentsToEvict(files, 130), ['old']);
      expect(documentsToEvict(files, 60), ['old', 'middle']);
    });

    test('never evicts the document just opened, even if it alone exceeds the limit', () {
      final files = [CachedFile('huge', 300, t0.add(const Duration(days: 9))), CachedFile('other', 10, t0)];
      expect(documentsToEvict(files, 200, keepId: 'huge'), ['other']);
    });
  });
}
