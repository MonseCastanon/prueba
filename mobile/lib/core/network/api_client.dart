import 'package:dio/dio.dart';
import '../constants/api_constants.dart';
import 'auth_interceptor.dart';
import 'error_interceptor.dart';

class ApiClient {
  ApiClient({
    required AuthInterceptor authInterceptor,
    ErrorInterceptor errorInterceptor = const ErrorInterceptor(),
    Dio? dio,
  }) : dio = dio ??
            Dio(
              BaseOptions(
                baseUrl: ApiConstants.baseUrl,
                connectTimeout: ApiConstants.connectTimeout,
                receiveTimeout: ApiConstants.receiveTimeout,
                headers: const <String, Object?>{
                  'Content-Type': 'application/json',
                },
              ),
            ) {
    if (dio == null) {
      this.dio.interceptors.add(_HostFallbackInterceptor(this.dio));
    }
    this.dio.interceptors.addAll(<Interceptor>[
      authInterceptor,
      errorInterceptor,
    ]);
  }

  final Dio dio;
}

class _HostFallbackInterceptor extends Interceptor {
  _HostFallbackInterceptor(this._primaryDio);

  final Dio _primaryDio;
  static const String _retriedKey = '_host_fallback_tried';

  @override
  Future<void> onError(
    DioException err,
    ErrorInterceptorHandler handler,
  ) async {
    final bool isConnectionFailure =
        err.type == DioExceptionType.connectionError ||
        err.type == DioExceptionType.connectionTimeout;
    final bool alreadyTried = err.requestOptions.extra[_retriedKey] == true;

    if (!isConnectionFailure || alreadyTried) {
      handler.next(err);
      return;
    }

    for (final String candidateBase in ApiConstants.fallbackBaseUrls) {
      if (candidateBase == _primaryDio.options.baseUrl) {
        continue;
      }
      final Dio probeDio = Dio(
        BaseOptions(
          baseUrl: candidateBase,
          connectTimeout: const Duration(seconds: 4),
          receiveTimeout: ApiConstants.receiveTimeout,
          headers: err.requestOptions.headers,
        ),
      );
      try {
        final Response<Object?> response = await probeDio.request<Object?>(
          err.requestOptions.path,
          data: err.requestOptions.data,
          queryParameters: err.requestOptions.queryParameters,
          options: Options(
            method: err.requestOptions.method,
            headers: err.requestOptions.headers,
            extra: <String, Object?>{
              ...err.requestOptions.extra,
              _retriedKey: true,
            },
          ),
        );
        _primaryDio.options.baseUrl = candidateBase;
        handler.resolve(response);
        return;
      } on DioException catch (probeErr) {
        if (probeErr.response != null) {
          _primaryDio.options.baseUrl = candidateBase;
          handler.reject(probeErr);
          return;
        }
      }
    }

    handler.next(err);
  }
}
