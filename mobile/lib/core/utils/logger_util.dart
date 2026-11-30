import 'dart:developer' as developer;

typedef LogSink = void Function(String message);

/// Logger seguro: enmascara tokens, contraseñas, OTP y PIN antes de emitir.
class LoggerUtil {
  LoggerUtil._();

  static const String maskedValue = '***';

  static final RegExp _bearer = RegExp(
    r'Bearer\s+[A-Za-z0-9\-._~+/]+=*',
    caseSensitive: false,
  );
  static final RegExp _jwt = RegExp(
    r'eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]*',
  );
  static final RegExp _sensitivePair = RegExp(
    r'''(["']?(?:password|contrasena|token|preAuthToken|otp|codigo|pin|authorization)["']?\s*[:=]\s*)(?:Bearer\s+)?(?:"[^"]*"|'[^']*'|[^\s,;}&]+)''',
    caseSensitive: false,
  );

  static LogSink _sink = _defaultSink;

  static void _defaultSink(String message) {
    developer.log(message, name: 'ecommerce');
  }

  /// Reemplaza el destino de los logs (útil para pruebas).
  static void setSink(LogSink sink) => _sink = sink;

  /// Restaura el destino por defecto.
  static void resetSink() => _sink = _defaultSink;

  /// Devuelve [input] sin información sensible.
  static String mask(String input) {
    return input
        .replaceAllMapped(
          _sensitivePair,
          (match) => '${match.group(1)}$maskedValue',
        )
        .replaceAll(_bearer, 'Bearer $maskedValue')
        .replaceAll(_jwt, maskedValue);
  }

  static void info(String message) => _sink('[INFO] ${mask(message)}');

  static void warning(String message) => _sink('[WARN] ${mask(message)}');

  static void error(String message) => _sink('[ERROR] ${mask(message)}');
}
