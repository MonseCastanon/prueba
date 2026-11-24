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
    this.dio.interceptors.addAll(<Interceptor>[
      authInterceptor,
      errorInterceptor,
    ]);
  }

  final Dio dio;
}
