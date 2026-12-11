import 'package:flutter_test/flutter_test.dart';
import 'package:tbiblmakina/core/time.dart';

import '../support/offline_execution_scenario.dart';

/// Scénario de recette 6b sur le PC et en CI (le même tourne sur un téléphone : `integration_test/`).
void main() {
  setUpAll(initTimeZones);

  testWidgets('CAS-TRN-03 executed offline to DONE, then synchronised; the refused part issue stays failed',
      offlineExecutionScenario);
}
