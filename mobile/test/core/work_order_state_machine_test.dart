import 'dart:convert';
import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/work_order_state_machine.dart';

/// Contrat publié par l'API (`WorkOrderTransitionsContractTest` le maintient identique au code).
Map<String, dynamic> loadContract() {
  final file = File('../docs/contracts/work-order-transitions.json');
  if (!file.existsSync()) throw StateError('contract file missing: ${file.absolute.path}');
  return jsonDecode(file.readAsStringSync()) as Map<String, dynamic>;
}

void main() {
  group('restricted copy against the API contract (ADR 0014 §6)', () {
    late Map<String, dynamic> contract;
    late List<Map<String, dynamic>> contractTransitions;

    setUpAll(() {
      contract = loadContract();
      contractTransitions = (contract['transitions'] as List).cast<Map<String, dynamic>>();
    });

    test('the copy was checked against the current contract version', () {
      expect(contract['contractVersion'], WorkOrderStateMachine.contractVersion);
    });

    test('the copy is exactly the EXECUTE part of the contract, preconditions included', () {
      final execute = {
        for (final t in contractTransitions)
          if (t['right'] == WorkOrderStateMachine.right)
            '${t['from']}->${t['to']}': (t['preconditions'] as List).cast<String>(),
      };
      final copy = {
        for (final t in WorkOrderStateMachine.transitions)
          '${t.from}->${t.to}': [for (final p in t.preconditions) p.code],
      };
      expect(copy, execute);
      for (final t in contractTransitions.where((t) => t['right'] == WorkOrderStateMachine.right)) {
        expect(t['commentRequired'], isFalse, reason: 'the phone does not ask for a transition comment');
      }
    });

    test('every precondition code exists in the contract', () {
      final codes = {for (final p in (contract['preconditions'] as List).cast<Map<String, dynamic>>()) p['code']};
      for (final p in TransitionPrecondition.values) {
        expect(codes, contains(p.code));
      }
    });

    test('ranks match the contract', () {
      expect(WorkOrderStateMachine.ranks, Map<String, int>.from(contract['ranks'] as Map));
    });
  });

  group('available transitions', () {
    test('the server list is followed while the status has not changed on the phone', () {
      expect(
        WorkOrderStateMachine.available(status: 'IN_PROGRESS', serverAllowed: ['WAITING_PARTS'], localStatusChange: false),
        ['WAITING_PARTS'],
      );
      expect(WorkOrderStateMachine.available(status: 'PLANNED', serverAllowed: [], localStatusChange: false), isEmpty);
    });

    test('after a status change offline, the copy gives the transitions of the local status', () {
      expect(
        WorkOrderStateMachine.available(status: 'IN_PROGRESS', serverAllowed: ['IN_PROGRESS'], localStatusChange: true),
        ['WAITING_PARTS', 'DONE'],
      );
      expect(WorkOrderStateMachine.available(status: 'DONE', serverAllowed: [], localStatusChange: true), isEmpty);
    });

    test('manager and validator transitions are never offered on the phone', () {
      expect(
        WorkOrderStateMachine.available(status: 'DONE', serverAllowed: ['CLOSED', 'IN_PROGRESS'], localStatusChange: false),
        isEmpty,
      );
    });
  });

  group('preconditions of DONE', () {
    final now = DateTime.utc(2026, 12, 8, 12);
    final stop = DateTime.utc(2026, 12, 8, 7);

    ExecutionSnapshot snapshot({
      String type = 'CORRECTIVE',
      String? report = 'Roulements remplacés',
      String? cause = 'c-wear',
      String? remedy = 'r-replace',
      int total = 2,
      int done = 2,
      bool running = false,
      bool finished = true,
      DateTime? restart,
    }) => ExecutionSnapshot(
      type: type,
      now: now,
      actionReport: report,
      causeCodeId: cause,
      remedyCodeId: remedy,
      tasksTotal: total,
      tasksDone: done,
      laborRunning: running,
      finishedLabor: finished,
      downtimeStart: stop,
      machineRestartedAt: restart,
    );

    test('everything missing is listed, in the order of the contract', () {
      final missing = WorkOrderStateMachine.missing('IN_PROGRESS', 'DONE',
          snapshot(report: ' ', done: 1, running: true, finished: false));
      expect(missing, [
        TransitionPrecondition.reportIncomplete,
        TransitionPrecondition.tasksIncomplete,
        TransitionPrecondition.laborRunning,
        TransitionPrecondition.laborRequired,
        TransitionPrecondition.restartTimeRequired,
      ]);
    });

    test('a corrective work order needs cause and remedy codes, a preventive one does not', () {
      expect(WorkOrderStateMachine.missing('IN_PROGRESS', 'DONE', snapshot(cause: null, restart: now)),
          [TransitionPrecondition.reportIncomplete]);
      expect(WorkOrderStateMachine.missing('IN_PROGRESS', 'DONE',
          snapshot(type: 'PREVENTIVE', cause: null, remedy: null, restart: now)), isEmpty);
    });

    test('the restart time lies between the downtime start and now, 5 minutes of tolerance', () {
      bool ok(DateTime restart) =>
          WorkOrderStateMachine.missing('IN_PROGRESS', 'DONE', snapshot(restart: restart)).isEmpty;
      expect(ok(stop.subtract(const Duration(minutes: 1))), isFalse);
      expect(ok(stop.add(const Duration(hours: 4))), isTrue);
      expect(ok(now.add(const Duration(minutes: 5))), isTrue);
      expect(ok(now.add(const Duration(minutes: 6))), isFalse);
    });

    test('no open downtime: no restart time needed', () {
      final s = ExecutionSnapshot(type: 'PREVENTIVE', now: now, actionReport: 'OK', finishedLabor: true);
      expect(WorkOrderStateMachine.missing('IN_PROGRESS', 'DONE', s), isEmpty);
    });

    test('starting a critical machine needs the completed lockout', () {
      final s = ExecutionSnapshot(type: 'PREVENTIVE', now: now, lotoRequired: true);
      expect(WorkOrderStateMachine.missing('PLANNED', 'IN_PROGRESS', s), [TransitionPrecondition.lockoutRequired]);
      final done = ExecutionSnapshot(type: 'PREVENTIVE', now: now, lotoRequired: true, lotoCompleted: true);
      expect(WorkOrderStateMachine.missing('PLANNED', 'IN_PROGRESS', done), isEmpty);
    });
  });

  test('ranks: done is more advanced than in progress, waiting parts is not', () {
    expect(WorkOrderStateMachine.isMoreAdvanced('DONE', 'IN_PROGRESS'), isTrue);
    expect(WorkOrderStateMachine.isMoreAdvanced('WAITING_PARTS', 'IN_PROGRESS'), isFalse);
  });
}
