import 'package:dio/dio.dart';
import '../error/exceptions.dart';
import '../utils/logger_util.dart';

class ErrorInterceptor extends Interceptor {
  const ErrorInterceptor();

  static AppException mapDioException(DioException err) {
    if (err.type == DioExceptionType.connectionTimeout ||
        err.type == DioExceptionType.sendTimeout ||
        err.type == DioExceptionType.receiveTimeout ||
        err.type == DioExceptionType.connectionError ||
        err.response == null) {
      return const NetworkTimeoutException();
    }

    final int status = err.response?.statusCode ?? 500;
    final Object? rawData = err.response?.data;
    final Map<String, Object?> data = rawData is Map<String, Object?>
        ? rawData
        : const <String, Object?>{};

    final String message = data['mensaje'] is String
        ? data['mensaje']! as String
        : 'Error en la comunicación con el servidor.';

    if (status == 401) {
      if (message == 'SESION_REVOCADA_O_EXPIRADA') {
        return const SessionRevokedException();
      }
      return UnauthorizedException(message);
    }

    if (status == 403) {
      return const ForbiddenException();
    }

    if (status == 409 && data['plataforma'] is String) {
      return SessionConflictException(
        plataforma: data['plataforma']! as String,
        fecha: data['fecha'] is String ? data['fecha']! as String : '',
        message: message,
      );
    }

    if (status == 400 || status == 429) {
      String? detailCode;
      final Object? detalles = data['detalles'];
      if (detalles is Map<String, Object?> && detalles['codigo'] is String) {
        detailCode = detalles['codigo']! as String;
      }
      return OtpException(
        message,
        statusCode: status,
        code: detailCode,
      );
    }

    if (status == 422) {
      final Object? datosPayload = data['datos'];
      return TransactionRejectedException(
        message,
        payload: datosPayload is Map<String, Object?> ? datosPayload : null,
      );
    }

    return ServerException(message, status);
  }

  @override
  void onError(DioException err, ErrorInterceptorHandler handler) {
    LoggerUtil.warning(
      'HTTP error ${err.response?.statusCode ?? 'NETWORK'} on ${err.requestOptions.path}',
    );
    handler.next(err);
  }
}
