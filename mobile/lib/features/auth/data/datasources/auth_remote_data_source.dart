import 'package:dio/dio.dart';
import '../../../../core/constants/api_constants.dart';
import '../../../../core/network/error_interceptor.dart';
import '../models/login_request_model.dart';
import '../models/login_response_model.dart';
import '../models/otp_validation_model.dart';
import '../models/register_client_model.dart';

abstract class AuthRemoteDataSource {
  Future<PreAuthResponseModel> login(LoginRequestModel request);
  Future<PreAuthResponseModel> forceCloseSessions(LoginRequestModel request);
  Future<LoginResponseModel> verifyOtp(OtpValidationModel request);
  Future<void> resendOtp(String preAuthToken);
  Future<void> logout();
  Future<RegisteredClientResponseModel> registerClient(
    RegisterClientRequestModel request,
  );
}

class AuthRemoteDataSourceImpl implements AuthRemoteDataSource {
  const AuthRemoteDataSourceImpl(this._dio);

  final Dio _dio;

  @override
  Future<PreAuthResponseModel> login(LoginRequestModel request) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.loginEndpoint,
        data: request.toJson(),
      );
      return PreAuthResponseModel.fromJson(
        response.data ?? const <String, Object?>{},
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<PreAuthResponseModel> forceCloseSessions(
    LoginRequestModel request,
  ) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.forceCloseEndpoint,
        data: request.toJson(),
      );
      return PreAuthResponseModel.fromJson(
        response.data ?? const <String, Object?>{},
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<LoginResponseModel> verifyOtp(OtpValidationModel request) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.verifyOtpEndpoint,
        data: request.toJson(),
      );
      return LoginResponseModel.fromJson(
        response.data ?? const <String, Object?>{},
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<void> resendOtp(String preAuthToken) async {
    try {
      await _dio.post<Map<String, Object?>>(
        ApiConstants.resendOtpEndpoint,
        data: <String, Object?>{'preAuthToken': preAuthToken},
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<void> logout() async {
    try {
      await _dio.post<Map<String, Object?>>(ApiConstants.logoutEndpoint);
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<RegisteredClientResponseModel> registerClient(
    RegisterClientRequestModel request,
  ) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.registerClientEndpoint,
        data: request.toJson(),
      );
      return RegisteredClientResponseModel.fromJson(
        response.data ?? const <String, Object?>{},
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }
}
