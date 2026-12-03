import 'package:dio/dio.dart';
import '../security/secure_storage_service.dart';
import '../utils/logger_util.dart';

typedef SessionExpiredCallback = void Function(String reason);

class AuthInterceptor extends Interceptor {
  AuthInterceptor({
    required SecureStorageService storageService,
    SessionExpiredCallback? onSessionExpired,
  })  : _storage = storageService,
        _expiredCallback = onSessionExpired;

  final SecureStorageService _storage;
  SessionExpiredCallback? _expiredCallback;

  void setOnSessionExpired(SessionExpiredCallback? callback) {
    _expiredCallback = callback;
  }

  @override
  Future<void> onRequest(
    RequestOptions options,
    RequestInterceptorHandler handler,
  ) async {
    final String? token = await _storage.readToken();
    if (token != null &&
        token.isNotEmpty &&
        !options.headers.containsKey('Authorization')) {
      options.headers['Authorization'] = 'Bearer $token';
    }
    LoggerUtil.info('HTTP ${options.method} ${options.path}');
    handler.next(options);
  }

  @override
  Future<void> onError(
    DioException err,
    ErrorInterceptorHandler handler,
  ) async {
    if (err.response?.statusCode == 401) {
      final Object? data = err.response?.data;
      String? mensaje;
      if (data is Map<String, Object?>) {
        final Object? msgVal = data['mensaje'];
        if (msgVal is String) {
          mensaje = msgVal;
        }
      }
      if (mensaje == 'SESION_REVOCADA_O_EXPIRADA') {
        await _storage.clearAll();
        _expiredCallback?.call(
          'Su sesión fue cerrada desde otro dispositivo o ha expirado.',
        );
      }
    }
    handler.next(err);
  }
}
