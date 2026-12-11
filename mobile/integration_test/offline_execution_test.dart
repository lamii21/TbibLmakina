import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import 'package:tbiblmakina/core/time.dart';

import '../test/support/offline_execution_scenario.dart';

/// Test d'intégration de la phase 6b sur un téléphone ou un émulateur Android :
/// `flutter test integration_test -d <appareil>` (vraie base SQLCipher du téléphone, vrai rendu).
/// Le même scénario tourne sur le PC et en CI : `test/integration/offline_execution_flow_test.dart`.
void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();
  setUpAll(initTimeZones);

  testWidgets('CAS-TRN-03 executed offline to DONE, then synchronised; the refused part issue stays failed',
      offlineExecutionScenario);
}
