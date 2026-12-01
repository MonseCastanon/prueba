import 'package:dio/dio.dart';
import '../../../../core/constants/api_constants.dart';
import '../../../../core/network/error_interceptor.dart';
import '../models/client_profile_model.dart';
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
  Future<ClientProfileModel?> fetchCurrentProfile();
  Future<List<ClientAccountSummaryModel>> fetchCurrentAccounts();
  Future<ClientProfileModel> patchProfile(
    ClientProfilePatchRequestModel request,
  );
  Future<List<String>> fetchEstadosMexico();
  Future<List<String>> fetchMunicipiosPorEstado(String estado);
  Future<List<Map<String, String>>> fetchInfoPorCodigoPostal(
    String codigoPostal,
  );
  Future<List<String>> fetchCallesCatalogo({
    String? codigoPostal,
    String? colonia,
    String? municipio,
    String? estado,
  });
  Future<void> sendRegistrationEmailCode(String correo);
  Future<void> verifyRegistrationEmailCode(String correo, String codigo);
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

  @override
  Future<ClientProfileModel?> fetchCurrentProfile() async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.consultClientEndpoint,
        data: const <String, Object?>{},
      );
      final Object? rawDatos = response.data?['datos'];
      if (rawDatos is List<Object?> && rawDatos.isNotEmpty) {
        final Object? first = rawDatos.first;
        if (first is Map<String, Object?>) {
          return ClientProfileModel.fromJson(first);
        }
      }
      return null;
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<List<ClientAccountSummaryModel>> fetchCurrentAccounts() async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.consultAccountsEndpoint,
        data: const <String, Object?>{},
      );
      final Object? rawDatos = response.data?['datos'];
      if (rawDatos is List<Object?>) {
        return rawDatos
            .whereType<Map<String, Object?>>()
            .map(ClientAccountSummaryModel.fromJson)
            .toList();
      }
      return const <ClientAccountSummaryModel>[];
    } catch (_) {
      return const <ClientAccountSummaryModel>[];
    }
  }

  @override
  Future<ClientProfileModel> patchProfile(
    ClientProfilePatchRequestModel request,
  ) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.patch<Map<String, Object?>>(
        ApiConstants.patchClientEndpoint,
        data: request.toJson(),
      );
      final Object? rawDatos = response.data?['datos'];
      final Map<String, Object?> datos = rawDatos is Map<String, Object?>
          ? rawDatos
          : (response.data ?? const <String, Object?>{});
      return ClientProfileModel.fromJson(datos);
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<List<String>> fetchEstadosMexico() async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.get<Map<String, Object?>>(
        ApiConstants.catalogEstadosEndpoint,
      );
      final Object? rawDatos = response.data?['datos'];
      if (rawDatos is List<Object?>) {
        final List<String> names = <String>[];
        for (final Object? item in rawDatos) {
          if (item is Map<String, Object?>) {
            final String name = (item['nombre']?.toString() ?? '').trim();
            if (name.isNotEmpty) {
              names.add(name);
            }
          }
        }
        return names;
      }
      return const <String>[];
    } catch (_) {
      return const <String>[];
    }
  }

  @override
  Future<List<String>> fetchMunicipiosPorEstado(String estado) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.catalogMunicipiosPorEstadoEndpoint,
        data: <String, Object?>{'estado': estado.trim()},
      );
      final Object? rawDatos = response.data?['datos'];
      if (rawDatos is Map<String, Object?>) {
        final Object? rawMuns = rawDatos['municipios'];
        if (rawMuns is List<Object?>) {
          return rawMuns
              .map((Object? e) => (e?.toString() ?? '').trim())
              .where((String s) => s.isNotEmpty)
              .toList();
        }
      }
      return const <String>[];
    } catch (_) {
      return const <String>[];
    }
  }

  @override
  Future<List<Map<String, String>>> fetchInfoPorCodigoPostal(
    String codigoPostal,
  ) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.catalogCodigoPostalEndpoint,
        data: <String, Object?>{'codigoPostal': codigoPostal.trim()},
      );
      final Object? rawDatos = response.data?['datos'];
      if (rawDatos is List<Object?>) {
        final List<Map<String, String>> result = <Map<String, String>>[];
        for (final Object? item in rawDatos) {
          if (item is Map<String, Object?>) {
            result.add(<String, String>{
              'estadoNombre': (item['estadoNombre']?.toString() ?? '').trim(),
              'municipioAlcaldia':
                  (item['municipioAlcaldia']?.toString() ?? '').trim(),
              'colonia': (item['colonia']?.toString() ?? '').trim(),
            });
          }
        }
        return result;
      }
      return const <Map<String, String>>[];
    } catch (_) {
      return const <Map<String, String>>[];
    }
  }

  @override
  Future<List<String>> fetchCallesCatalogo({
    String? codigoPostal,
    String? colonia,
    String? municipio,
    String? estado,
  }) async {
    try {
      final Response<Map<String, Object?>> response =
          await _dio.post<Map<String, Object?>>(
        ApiConstants.catalogCallesEndpoint,
        data: <String, Object?>{
          if (codigoPostal != null && codigoPostal.trim().isNotEmpty)
            'codigoPostal': codigoPostal.trim(),
          if (colonia != null && colonia.trim().isNotEmpty)
            'colonia': colonia.trim(),
          if (municipio != null && municipio.trim().isNotEmpty)
            'municipio': municipio.trim(),
          if (estado != null && estado.trim().isNotEmpty)
            'estado': estado.trim(),
        },
      );
      final Object? rawDatos = response.data?['datos'];
      if (rawDatos is List<Object?>) {
        return rawDatos
            .map((Object? e) => (e?.toString() ?? '').trim())
            .where((String s) => s.isNotEmpty)
            .toList();
      }
      return const <String>[];
    } catch (_) {
      return const <String>[];
    }
  }

  @override
  Future<void> sendRegistrationEmailCode(String correo) async {
    try {
      await _dio.post<Map<String, Object?>>(
        ApiConstants.sendRegistrationEmailCodeEndpoint,
        data: <String, Object?>{'correo': correo.trim().toLowerCase()},
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }

  @override
  Future<void> verifyRegistrationEmailCode(
    String correo,
    String codigo,
  ) async {
    try {
      await _dio.post<Map<String, Object?>>(
        ApiConstants.verifyRegistrationEmailCodeEndpoint,
        data: <String, Object?>{
          'correo': correo.trim().toLowerCase(),
          'codigo': codigo.trim(),
        },
      );
    } on DioException catch (e) {
      throw ErrorInterceptor.mapDioException(e);
    }
  }
}
