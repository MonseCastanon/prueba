import 'package:flutter_test/flutter_test.dart';
import 'package:ecommerce_mobile/core/utils/logger_util.dart';

void main() {
  group('LoggerUtil.mask', () {
    test('enmascara cabeceras Bearer', () {
      expect(
        LoggerUtil.mask('Authorization: Bearer abc.def-123'),
        'Authorization: ***',
      );
    });

    test('enmascara Bearer aislado', () {
      expect(LoggerUtil.mask('header Bearer abc123'), 'header Bearer ***');
    });

    test('enmascara JWT sueltos', () {
      const jwt = 'eyJhbGciOi.eyJzdWIiOiIxIn0.firma_123';
      expect(LoggerUtil.mask('valor $jwt fin'), 'valor *** fin');
    });

    test('enmascara pares sensibles', () {
      expect(LoggerUtil.mask('password=secreta1 user=ana'), 'password=*** user=ana');
      expect(LoggerUtil.mask('{"otp": "123456"}'), '{"otp": ***}');
      expect(LoggerUtil.mask('pin: 1234'), 'pin: ***');
    });

    test('no altera texto sin datos sensibles', () {
      expect(LoggerUtil.mask('Catalogo cargado'), 'Catalogo cargado');
    });
  });

  group('LoggerUtil niveles', () {
    final captured = <String>[];

    setUp(() {
      captured.clear();
      LoggerUtil.setSink(captured.add);
    });

    tearDown(LoggerUtil.resetSink);

    test('emite info, warning y error enmascarados', () {
      LoggerUtil.info('token=xyz');
      LoggerUtil.warning('pin=9999');
      LoggerUtil.error('otp=111111');

      expect(captured, [
        '[INFO] token=***',
        '[WARN] pin=***',
        '[ERROR] otp=***',
      ]);
    });

    test('el sink por defecto no lanza excepciones', () {
      LoggerUtil.resetSink();
      expect(() => LoggerUtil.info('mensaje'), returnsNormally);
    });
  });
}
