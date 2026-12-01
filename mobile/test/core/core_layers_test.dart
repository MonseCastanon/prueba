import 'package:dio/dio.dart';
import 'package:ecommerce_mobile/core/constants/api_constants.dart';
import 'package:ecommerce_mobile/core/constants/app_colors.dart';
import 'package:ecommerce_mobile/core/di/injection_container.dart';
import 'package:ecommerce_mobile/core/error/exceptions.dart';
import 'package:ecommerce_mobile/core/error/failures.dart';
import 'package:ecommerce_mobile/core/network/api_client.dart';
import 'package:ecommerce_mobile/core/network/auth_interceptor.dart';
import 'package:ecommerce_mobile/core/network/error_interceptor.dart';
import 'package:ecommerce_mobile/core/routes/app_routes.dart';
import 'package:ecommerce_mobile/core/security/secure_storage_service.dart';
import 'package:ecommerce_mobile/core/theme/app_theme.dart';
import 'package:ecommerce_mobile/core/validators/form_validators.dart';
import 'package:flutter_test/flutter_test.dart';

class InMemoryStoragePort implements SecureStoragePort {
  final Map<String, String> _store = <String, String>{};

  @override
  Future<void> delete({required String key}) async {
    _store.remove(key);
  }

  @override
  Future<String?> read({required String key}) async {
    return _store[key];
  }

  @override
  Future<void> write({required String key, required String? value}) async {
    if (value == null) {
      _store.remove(key);
    } else {
      _store[key] = value;
    }
  }
}

class _CapturingAdapter implements HttpClientAdapter {
  RequestOptions? lastOptions;

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<List<int>>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    lastOptions = options;
    return ResponseBody.fromString(
      '{"mensaje":"SESION_REVOCADA_O_EXPIRADA"}',
      401,
      headers: <String, List<String>>{
        Headers.contentTypeHeader: <String>[Headers.jsonContentType],
      },
    );
  }

  @override
  void close({bool force = false}) {}
}

void main() {
  group('SecureStorageService & AuthInterceptor', () {
    late InMemoryStoragePort port;
    late SecureStorageService storageService;

    setUp(() {
      port = InMemoryStoragePort();
      storageService = SecureStorageService(port);
    });

    test('guarda, lee y elimina el JWT y la sesión JSON de forma segura', () async {
      expect(await storageService.readToken(), isNull);
      expect(await storageService.readSessionJson(), isNull);

      await storageService.saveToken('jwt-123');
      await storageService.saveSessionJson(<String, Object?>{
        'token': 'jwt-123',
        'correo': 'ana@empresa.com',
      });

      expect(await storageService.readToken(), 'jwt-123');
      final Map<String, Object?>? session = await storageService.readSessionJson();
      expect(session?['correo'], 'ana@empresa.com');

      await port.write(key: 'auth_user_session_json', value: '{corrupto');
      expect(await storageService.readSessionJson(), isNull);

      await storageService.clearAll();
      expect(await storageService.readToken(), isNull);
    });

    test('AuthInterceptor inyecta Bearer y limpia ante 401 SESION_REVOCADA_O_EXPIRADA', () async {
      await storageService.saveToken('tok-abc');
      String? expiredMsg;

      final AuthInterceptor authInterceptor = AuthInterceptor(
        storageService: storageService,
      )..setOnSessionExpired((String reason) {
          expiredMsg = reason;
        });

      final Dio dio = Dio();
      final _CapturingAdapter adapter = _CapturingAdapter();
      dio.httpClientAdapter = adapter;
      final ApiClient client = ApiClient(
        authInterceptor: authInterceptor,
        dio: dio,
      );

      await expectLater(
        () => client.dio.get<Object?>('/recurso-protegido'),
        throwsA(isA<DioException>()),
      );

      expect(adapter.lastOptions?.headers['Authorization'], 'Bearer tok-abc');
      expect(await storageService.readToken(), isNull);
      expect(expiredMsg, contains('cerrada desde otro dispositivo'));
    });
  });

  group('ErrorInterceptor y Failures', () {
    final RequestOptions req = RequestOptions(path: '/api');

    test('mapea timeouts, 401, 409, 400/429, 422 y 500 a AppExceptions', () {
      final AppException timeoutEx = ErrorInterceptor.mapDioException(
        DioException(
          requestOptions: req,
          type: DioExceptionType.connectionTimeout,
        ),
      );
      expect(timeoutEx, isA<NetworkTimeoutException>());
      expect(timeoutEx.toString(), contains('AppException'));

      final AppException revokedEx = ErrorInterceptor.mapDioException(
        DioException(
          requestOptions: req,
          response: Response<Object?>(
            requestOptions: req,
            statusCode: 401,
            data: <String, Object?>{'mensaje': 'SESION_REVOCADA_O_EXPIRADA'},
          ),
        ),
      );
      expect(revokedEx, isA<SessionRevokedException>());

      final AppException unauthEx = ErrorInterceptor.mapDioException(
        DioException(
          requestOptions: req,
          response: Response<Object?>(
            requestOptions: req,
            statusCode: 401,
            data: <String, Object?>{'mensaje': 'Credenciales inválidas'},
          ),
        ),
      );
      expect(unauthEx, isA<UnauthorizedException>());

      final AppException conflictEx = ErrorInterceptor.mapDioException(
        DioException(
          requestOptions: req,
          response: Response<Object?>(
            requestOptions: req,
            statusCode: 409,
            data: <String, Object?>{
              'plataforma': 'WEB',
              'fecha': '2026-01-01T10:00:00Z',
              'mensaje': 'Conflicto activo',
            },
          ),
        ),
      );
      expect(conflictEx, isA<SessionConflictException>());

      final AppException otpEx = ErrorInterceptor.mapDioException(
        DioException(
          requestOptions: req,
          response: Response<Object?>(
            requestOptions: req,
            statusCode: 429,
            data: <String, Object?>{
              'mensaje': 'Intentos agotados',
              'detalles': <String, Object?>{'codigo': 'INTENTOS_AGOTADOS'},
            },
          ),
        ),
      );
      expect(otpEx, isA<OtpException>());
      expect(otpEx.code, 'INTENTOS_AGOTADOS');

      final AppException txRejectedEx = ErrorInterceptor.mapDioException(
        DioException(
          requestOptions: req,
          response: Response<Object?>(
            requestOptions: req,
            statusCode: 422,
            data: <String, Object?>{
              'mensaje': 'Saldo insuficiente',
              'datos': <String, Object?>{'estado': 'REVERSADA'},
            },
          ),
        ),
      );
      expect(txRejectedEx, isA<TransactionRejectedException>());

      final AppException serverEx = ErrorInterceptor.mapDioException(
        DioException(
          requestOptions: req,
          response: Response<Object?>(
            requestOptions: req,
            statusCode: 500,
            data: <String, Object?>{'mensaje': 'Fallo interno'},
          ),
        ),
      );
      expect(serverEx, isA<ServerException>());
    });

    test('instancia Failures equatables y valida FormValidators, Theme, Routes y DI', () async {
      expect(const NetworkFailure().props, isNotEmpty);
      expect(const UnauthorizedFailure().props, isNotEmpty);
      expect(
        const SessionConflictFailure(
          plataforma: 'WEB',
          fecha: 'hoy',
          message: 'conflicto',
        ).props,
        hasLength(3),
      );
      expect(const OtpFailure('err', code: 'C1').props, hasLength(2));
      expect(const ServerFailure().props, isNotEmpty);

      expect(FormValidators.validateEmail('invalido'), isNotNull);
      expect(FormValidators.validateEmail('ana@empresa.com'), isNull);
      expect(FormValidators.validatePassword('12'), isNotNull);
      expect(FormValidators.validatePassword('1234'), isNull);
      expect(FormValidators.validateOtp('12a'), isNotNull);
      expect(FormValidators.validateOtp('123456'), isNull);
      expect(FormValidators.validatePin('12'), isNotNull);
      expect(FormValidators.validatePin('1234'), isNull);
      expect(FormValidators.validateAccount('123'), isNotNull);
      expect(FormValidators.validateAccount('9080512384'), isNull);
      expect(FormValidators.validateReference('12'), isNotNull);
      expect(FormValidators.validateReference('5512345678'), isNull);
      expect(
        FormValidators.validateGeneralText(
          'Abogado / Asesor Jurídico',
          'La ocupación',
        ),
        isNull,
      );
      expect(
        FormValidators.validateGeneralText('Enfermero(a)', 'La ocupación'),
        isNull,
      );
      expect(FormValidators.validatePhone10('5512345678'), isNull);
      expect(FormValidators.validatePhone10('12345'), isNotNull);

      expect(AppTheme.lightTheme.primaryColor, isNotNull);
      expect(AppColors.primary, isNotNull);
      expect(ApiConstants.loginEndpoint, '/auth/login');
      expect(AppRoutes.catalog, '/catalog');

      await initDependencies(customStoragePort: InMemoryStoragePort());
      expect(sl<ApiClient>().dio.options.connectTimeout, const Duration(seconds: 15));
      expect(sl<ApiClient>().dio.options.receiveTimeout, const Duration(seconds: 30));
    });
  });
}
