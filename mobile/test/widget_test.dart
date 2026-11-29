import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:tbiblmakina/main.dart';

void main() {
  testWidgets('affiche le nom et le slogan en français', (tester) async {
    await tester.pumpWidget(const TbibLmakinaApp(locale: Locale('fr')));
    await tester.pumpAndSettle();

    expect(find.text('TbibLmakina'), findsOneWidget);
    expect(find.text('Tbib lmakina, ta bla réseau'), findsOneWidget);
  });

  testWidgets("passe en RTL pour l'arabe", (tester) async {
    await tester.pumpWidget(const TbibLmakinaApp(locale: Locale('ar')));
    await tester.pumpAndSettle();

    final context = tester.element(find.byType(HomeScreen));
    expect(Directionality.of(context), TextDirection.rtl);
    expect(find.text('طبيب الماكينة'), findsOneWidget);
  });
}
