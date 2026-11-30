class AppException implements Exception {
  const AppException(this.message, {this.statusCode, this.code});

  final String message;
  final int? statusCode;
  final String? code;

  @override
  String toString() => 'AppException(status: $statusCode, code: $code, message: $message)';
}

class NetworkTimeoutException extends AppException {
  const NetworkTimeoutException([
    super.message = 'Tiempo de espera agotado o sin conexión de red.',
  ]);
}

class SessionRevokedException extends AppException {
  const SessionRevokedException([
    super.message = 'Su sesión fue cerrada desde otro dispositivo o ha expirado.',
  ]) : super(statusCode: 401, code: 'SESION_REVOCADA_O_EXPIRADA');
}

class UnauthorizedException extends AppException {
  const UnauthorizedException([
    super.message = 'Credenciales inválidas o no autorizado.',
  ]) : super(statusCode: 401);
}

class ForbiddenException extends AppException {
  const ForbiddenException([
    super.message = 'No posee los privilegios requeridos para esta operación.',
  ]) : super(statusCode: 403);
}

class SessionConflictException extends AppException {
  const SessionConflictException({
    required this.plataforma,
    required this.fecha,
    required String message,
  }) : super(message, statusCode: 409, code: 'SESSION_CONFLICT');

  final String plataforma;
  final String fecha;
}

class OtpException extends AppException {
  const OtpException(
    super.message, {
    super.statusCode = 400,
    super.code,
  });
}

class TransactionRejectedException extends AppException {
  const TransactionRejectedException(
    super.message, {
    this.payload,
  }) : super(statusCode: 422);

  final Map<String, Object?>? payload;
}

class ServerException extends AppException {
  const ServerException([
    super.message = 'Error en la comunicación con el servidor.',
    int? statusCode,
  ]) : super(statusCode: statusCode);
}
