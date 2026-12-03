import 'package:bloc_test/bloc_test.dart';
import 'package:dio/dio.dart';
import 'package:ecommerce_mobile/core/security/secure_storage_service.dart';
import 'package:ecommerce_mobile/features/auth/data/datasources/auth_local_data_source.dart';
import 'package:ecommerce_mobile/features/auth/data/datasources/auth_remote_data_source.dart';
import 'package:ecommerce_mobile/features/auth/data/repositories/auth_repository_impl.dart';
import 'package:ecommerce_mobile/features/auth/domain/entities/auth_status.dart';
import 'package:ecommerce_mobile/features/auth/domain/entities/registration_data.dart';
import 'package:ecommerce_mobile/features/auth/domain/usecases/login_usecase.dart';
import 'package:ecommerce_mobile/features/auth/domain/usecases/logout_usecase.dart';
import 'package:ecommerce_mobile/features/auth/domain/usecases/register_client_usecase.dart';
import 'package:ecommerce_mobile/features/auth/domain/usecases/terminate_other_sessions_usecase.dart';
import 'package:ecommerce_mobile/features/auth/domain/usecases/verify_otp_usecase.dart';
import 'package:ecommerce_mobile/features/auth/presentation/bloc/auth_bloc.dart';
import 'package:ecommerce_mobile/features/auth/presentation/bloc/auth_event.dart';
import 'package:ecommerce_mobile/features/auth/presentation/bloc/auth_state.dart';
import 'package:ecommerce_mobile/features/catalog/data/datasources/catalog_remote_data_source.dart';
import 'package:ecommerce_mobile/features/catalog/data/repositories/catalog_repository_impl.dart';
import 'package:ecommerce_mobile/features/catalog/domain/usecases/get_catalog_usecase.dart';
import 'package:ecommerce_mobile/features/catalog/presentation/bloc/catalog_bloc.dart';
import 'package:ecommerce_mobile/features/catalog/presentation/bloc/catalog_event.dart';
import 'package:ecommerce_mobile/features/catalog/presentation/bloc/catalog_state.dart';
import 'package:ecommerce_mobile/features/history/data/datasources/history_remote_data_source.dart';
import 'package:ecommerce_mobile/features/history/data/repositories/history_repository_impl.dart';
import 'package:ecommerce_mobile/features/history/domain/usecases/get_successful_history_usecase.dart';
import 'package:ecommerce_mobile/features/history/presentation/bloc/history_bloc.dart';
import 'package:ecommerce_mobile/features/history/presentation/bloc/history_event.dart';
import 'package:ecommerce_mobile/features/history/presentation/bloc/history_state.dart';
import 'package:ecommerce_mobile/features/purchase/data/datasources/purchase_remote_data_source.dart';
import 'package:ecommerce_mobile/features/purchase/data/repositories/purchase_repository_impl.dart';
import 'package:ecommerce_mobile/features/purchase/domain/usecases/execute_purchase_usecase.dart';
import 'package:ecommerce_mobile/features/purchase/domain/usecases/verify_transaction_status_usecase.dart';
import 'package:ecommerce_mobile/features/purchase/presentation/bloc/purchase_bloc.dart';
import 'package:ecommerce_mobile/features/purchase/presentation/bloc/purchase_event.dart';
import 'package:ecommerce_mobile/features/purchase/presentation/bloc/purchase_state.dart';
import 'package:flutter_test/flutter_test.dart';
import '../core/core_layers_test.dart';

class FakeHttpClientAdapter implements HttpClientAdapter {
  FakeHttpClientAdapter(this.handler);

  final ResponseBody Function(RequestOptions options) handler;

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<List<int>>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    return handler(options);
  }

  @override
  void close({bool force = false}) {}
}

Dio createFakeDio(ResponseBody Function(RequestOptions options) handler) {
  final Dio dio = Dio();
  dio.httpClientAdapter = FakeHttpClientAdapter(handler);
  return dio;
}

void main() {
  group('Auth Feature (Data, Domain & AuthBloc)', () {
    late SecureStorageService storageService;
    late AuthLocalDataSourceImpl localDataSource;

    setUp(() {
      storageService = SecureStorageService(InMemoryStoragePort());
      localDataSource = AuthLocalDataSourceImpl(storageService);
    });

    blocTest<AuthBloc, AuthState>(
      'flujo completo Login -> 2FA Verify -> Session Restored -> Logout',
      build: () {
        final Dio dio = createFakeDio((RequestOptions options) {
          if (options.path == '/auth/login') {
            return ResponseBody.fromString(
              '{"preAuthToken":"pre-1","expiresIn":300000,"mensaje":"OTP enviado"}',
              200,
              headers: <String, List<String>>{
                Headers.contentTypeHeader: <String>[Headers.jsonContentType],
              },
            );
          }
          if (options.path == '/auth/2fa/reenviar') {
            return ResponseBody.fromString(
              '{"ok":true}',
              200,
              headers: <String, List<String>>{
                Headers.contentTypeHeader: <String>[Headers.jsonContentType],
              },
            );
          }
          if (options.path == '/auth/2fa/validar') {
            return ResponseBody.fromString(
              '{"token":"jwt-mob","correo":"ana@empresa.com","rol":"ROLE_CLIENTE","plataforma":"MOBILE","clienteId":10}',
              200,
              headers: <String, List<String>>{
                Headers.contentTypeHeader: <String>[Headers.jsonContentType],
              },
            );
          }
          return ResponseBody.fromString(
            '{"ok":true}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        });

        final AuthRepositoryImpl repo = AuthRepositoryImpl(
          remoteDataSource: AuthRemoteDataSourceImpl(dio),
          localDataSource: localDataSource,
        );

        return AuthBloc(
          loginUseCase: LoginUseCase(repo),
          verifyOtpUseCase: VerifyOtpUseCase(repo),
          terminateOtherSessionsUseCase: TerminateOtherSessionsUseCase(repo),
          logoutUseCase: LogoutUseCase(repo),
        );
      },
      wait: const Duration(milliseconds: 100),
      act: (AuthBloc bloc) async {
        bloc.add(
          const AuthLoginRequestedEvent(
            correo: 'ana@empresa.com',
            password: 'Password123',
          ),
        );
        await bloc.stream.firstWhere((AuthState s) => !s.loading);
        bloc.add(const AuthOtpResendRequestedEvent());
        await bloc.stream.firstWhere((AuthState s) => !s.loading);
        bloc.add(const AuthOtpSubmittedEvent(codigo: '123456'));
        await bloc.stream.firstWhere((AuthState s) => !s.loading);
        bloc.add(const AuthCheckRequestedEvent());
        await bloc.stream.firstWhere((AuthState s) => !s.loading);
        bloc.add(const AuthLogoutRequestedEvent());
      },
      verify: (_) async {
        expect(await storageService.readToken(), isNull);
      },
      expect: () => <Matcher>[
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.status,
          'status',
          AuthStatusKind.otpRequired,
        ),
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.infoMessage,
          'info',
          contains('Nuevo código'),
        ),
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.status,
          'status',
          AuthStatusKind.authenticated,
        ),
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.session?.token,
          'restored token',
          'jwt-mob',
        ),
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.status,
          'status',
          AuthStatusKind.unauthenticated,
        ),
      ],
    );

    blocTest<AuthBloc, AuthState>(
      'detecta conflicto 409 y permite forzar el cierre de la otra sesión',
      build: () {
        final Dio dio = createFakeDio((RequestOptions options) {
          if (options.path == '/auth/login') {
            return ResponseBody.fromString(
              '{"plataforma":"WEB","fecha":"2026-01-01T10:00:00Z","mensaje":"Sesión activa en WEB"}',
              409,
              headers: <String, List<String>>{
                Headers.contentTypeHeader: <String>[Headers.jsonContentType],
              },
            );
          }
          return ResponseBody.fromString(
            '{"preAuthToken":"pre-forced","expiresIn":300000,"mensaje":"OTP enviado"}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        });

        final AuthRepositoryImpl repo = AuthRepositoryImpl(
          remoteDataSource: AuthRemoteDataSourceImpl(dio),
          localDataSource: localDataSource,
        );

        return AuthBloc(
          loginUseCase: LoginUseCase(repo),
          verifyOtpUseCase: VerifyOtpUseCase(repo),
          terminateOtherSessionsUseCase: TerminateOtherSessionsUseCase(repo),
          logoutUseCase: LogoutUseCase(repo),
        );
      },
      wait: const Duration(milliseconds: 50),
      act: (AuthBloc bloc) async {
        bloc.add(
          const AuthLoginRequestedEvent(
            correo: 'ana@empresa.com',
            password: 'Password123',
          ),
        );
        await Future<void>.delayed(const Duration(milliseconds: 20));
        bloc.add(const AuthForceCloseSessionEvent());
        await Future<void>.delayed(const Duration(milliseconds: 20));
        bloc.add(
          const AuthSessionExpiredEvent(reason: 'Sesión revocada remotamente'),
        );
      },
      expect: () => <Matcher>[
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.status,
          'status',
          AuthStatusKind.conflictDetected,
        ),
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.preAuthToken,
          'preAuthToken',
          'pre-forced',
        ),
        isA<AuthState>().having(
          (AuthState s) => s.errorMessage,
          'expired reason',
          'Sesión revocada remotamente',
        ),
      ],
    );

    blocTest<AuthBloc, AuthState>(
      'registra un nuevo cliente mediante POST /clientes y limpia el estado de registro',
      build: () {
        final Dio dio = createFakeDio((RequestOptions options) {
          if (options.path == '/clientes') {
            return ResponseBody.fromString(
              '{"status":201,"mensaje":"Cliente registrado exitosamente","datos":{"id":77,"nombre":"Juan","apellidoPaterno":"Perez","correo":"juan@dominio.com","cuentas":[{"id":1,"numeroCuenta":"9080112233445566","saldo":100.0,"estatus":"ACTIVA","activa":true}]}}',
              201,
              headers: <String, List<String>>{
                Headers.contentTypeHeader: <String>[Headers.jsonContentType],
              },
            );
          }
          return ResponseBody.fromString('{}', 200);
        });

        final AuthRepositoryImpl repo = AuthRepositoryImpl(
          remoteDataSource: AuthRemoteDataSourceImpl(dio),
          localDataSource: localDataSource,
        );

        return AuthBloc(
          loginUseCase: LoginUseCase(repo),
          verifyOtpUseCase: VerifyOtpUseCase(repo),
          terminateOtherSessionsUseCase: TerminateOtherSessionsUseCase(repo),
          logoutUseCase: LogoutUseCase(repo),
          registerClientUseCase: RegisterClientUseCase(repo),
        );
      },
      act: (AuthBloc bloc) async {
        bloc.add(
          const AuthRegisterClientRequestedEvent(
            input: RegistrationInput(
              nombre: 'Juan',
              apellidoPaterno: 'Perez',
              apellidoMaterno: 'Lopez',
              fechaNacimiento: '1995-08-15',
              curp: 'PELJ950815HDFRPR01',
              rfc: 'PELJ950815XXX',
              sexo: 'M',
              estadoCivil: 'SOLTERO',
              correo: 'juan@dominio.com',
              telefonoMovil: '5512345678',
              ocupacion: 'Ingeniero',
              empresa: 'Tech SA',
              ingresoMensual: 35000.0,
              calle: 'Av Insurgentes',
              numeroExterior: '100',
              colonia: 'Centro',
              municipio: 'Benito Juarez',
              estado: 'Ciudad de Mexico',
              codigoPostal: '03940',
              password: 'Password123!',
              pin: '1234',
            ),
          ),
        );
        await bloc.stream.firstWhere((AuthState s) => !s.loading);
        bloc.add(const AuthClearRegistrationResultEvent());
      },
      expect: () => <Matcher>[
        isA<AuthState>().having((AuthState s) => s.loading, 'loading', true),
        isA<AuthState>().having(
          (AuthState s) => s.registeredClient?.numeroCuenta,
          'numeroCuenta',
          '9080112233445566',
        ),
        isA<AuthState>().having(
          (AuthState s) => s.registeredClient,
          'cleared',
          isNull,
        ),
      ],
    );
  });

  group('Catalog Feature (Data, Domain & CatalogBloc)', () {
    blocTest<CatalogBloc, CatalogState>(
      'carga catálogo, reutiliza caché y filtra por categoría y búsqueda',
      build: () {
        final Dio dio = createFakeDio((RequestOptions options) {
          return ResponseBody.fromString(
            '{"codigo":0,"mensaje":"OK","claveEstado":"OK","totalRegistros":2,"productos":['
            '{"idProducto":101,"producto":"Recarga Telcel","idServicio":1,"servicio":"Telefonía","precio":"100.00"},'
            '{"idProducto":202,"producto":"Pago CFE","idServicio":2,"servicio":"Electricidad","precio":"0"}'
            ']}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        });
        final CatalogRepositoryImpl repo = CatalogRepositoryImpl(
          CatalogRemoteDataSourceImpl(dio),
        );
        return CatalogBloc(getCatalogUseCase: GetCatalogUseCase(repo));
      },
      act: (CatalogBloc bloc) async {
        bloc.add(const CatalogStartedEvent());
        await Future<void>.delayed(const Duration(milliseconds: 20));
        bloc.add(const CatalogCategorySelectedEvent('Electricidad'));
        bloc.add(const CatalogCategorySelectedEvent('TODAS'));
        bloc.add(const CatalogSearchChangedEvent('Telcel'));
      },
      expect: () => <Matcher>[
        isA<CatalogState>().having((CatalogState s) => s.loading, 'loading', true),
        isA<CatalogState>().having(
          (CatalogState s) => s.filteredProducts.length,
          'initial count',
          2,
        ),
        isA<CatalogState>().having(
          (CatalogState s) => s.filteredProducts.single.idProducto,
          'electricidad only',
          202,
        ),
        isA<CatalogState>().having(
          (CatalogState s) => s.filteredProducts.length,
          'all again',
          2,
        ),
        isA<CatalogState>().having(
          (CatalogState s) => s.filteredProducts.single.idProducto,
          'telcel search',
          101,
        ),
      ],
    );
  });

  group('Purchase Feature (Idempotencia, Anti-Doble-Clic y Timeout Recovery)', () {
    test('generateUuidV4 produce un UUID de 36 caracteres válido', () {
      final String uuid = PurchaseBloc.generateUuidV4();
      expect(uuid.length, 36);
    });

    test('generateIdDocumento produce formato DOC-YYYYMMDD-XXXXXXXX válido', () {
      final String doc = PurchaseBloc.generateIdDocumento();
      expect(doc, matches(RegExp(r'^DOC-\d{8}-[0-9A-F]{8}$')));
      expect(doc.length, 21);
    });

    blocTest<PurchaseBloc, PurchaseState>(
      'ante timeout de red NO reintenta el cobro y consulta /pagos-servicios/consulta',
      build: () {
        final Dio dio = createFakeDio((RequestOptions options) {
          if (options.path == '/pagos-servicios') {
            throw DioException(
              requestOptions: options,
              type: DioExceptionType.receiveTimeout,
            );
          }
          return ResponseBody.fromString(
            '{"status":200,"mensaje":"OK","datos":{"idTransaccion":"tx-1","idDocumento":"DOC-1","upc":"U1","numeroCuenta":"****2384","idProducto":101,"idServicio":1,"referencia":"****5678","monto":100.0,"estado":"PENDIENTE","mensaje":"En validación","fecha":"2026-01-01T10:00:00Z","legend":"Aplica en todo México"}}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        });

        final PurchaseRepositoryImpl repo = PurchaseRepositoryImpl(
          PurchaseRemoteDataSourceImpl(dio),
        );

        return PurchaseBloc(
          executePurchaseUseCase: ExecutePurchaseUseCase(repo),
          verifyTransactionStatusUseCase: VerifyTransactionStatusUseCase(repo),
        );
      },
      wait: const Duration(milliseconds: 50),
      act: (PurchaseBloc bloc) async {
        const PurchaseSubmittedEvent evt = PurchaseSubmittedEvent(
          numeroCuenta: '9080512384',
          idServicio: 1,
          idProducto: 101,
          referencia: '5512345678',
          monto: 100,
          pin: '1234',
          customIdDocumento: 'DOC-1',
        );
        bloc
          ..add(evt)
          ..add(evt);
      },
      expect: () => <Matcher>[
        isA<PurchaseState>().having(
          (PurchaseState s) => s.status,
          'processing',
          PurchaseFlowStatus.processing,
        ),
        isA<PurchaseState>().having(
          (PurchaseState s) => s.status,
          'verifying after timeout',
          PurchaseFlowStatus.verifying,
        ),
        isA<PurchaseState>()
            .having(
              (PurchaseState s) => s.result?.estado,
              'verified status',
              'PENDIENTE',
            )
            .having(
              (PurchaseState s) => s.result?.legend,
              'verified legend',
              'Aplica en todo México',
            ),
      ],
    );
  });

  group('History Feature (Paginación de compras EXITOSAS)', () {
    blocTest<HistoryBloc, HistoryState>(
      'carga la primera página y concatena la segunda con HistoryLoadMoreEvent',
      build: () {
        final Dio dio = createFakeDio((RequestOptions options) {
          final Object? rawPage = options.queryParameters['page'];
          final int page = rawPage is int ? rawPage : int.tryParse('$rawPage') ?? 0;
          return ResponseBody.fromString(
            '{"status":200,"mensaje":"OK","datos":{"contenido":[{"idTransaccion":"tx-$page","referenciaEnmascarada":"****1234","monto":150.0,"fechaEnvio":"2026-01-01","autorizacionProveedor":"AUT-$page","idProducto":101,"descripcionProducto":"Telcel 150","legend":"Vigencia 30 días"}],"pagina":$page,"tamano":10,"totalElementos":2,"totalPaginas":2}}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        });
        final HistoryRepositoryImpl repo = HistoryRepositoryImpl(
          HistoryRemoteDataSourceImpl(dio),
        );
        return HistoryBloc(
          getHistoryUseCase: GetSuccessfulHistoryUseCase(repo),
        );
      },
      wait: const Duration(milliseconds: 50),
      act: (HistoryBloc bloc) async {
        bloc.add(const HistoryStartedEvent());
        await Future<void>.delayed(const Duration(milliseconds: 30));
        bloc.add(const HistoryLoadMoreEvent());
      },
      expect: () => <Matcher>[
        isA<HistoryState>().having((HistoryState s) => s.loading, 'loading', true),
        isA<HistoryState>()
            .having(
              (HistoryState s) => s.items.length,
              'page 0 count',
              1,
            )
            .having(
              (HistoryState s) => s.items.first.legend,
              'legend parsed',
              'Vigencia 30 días',
            ),
        isA<HistoryState>().having(
          (HistoryState s) => s.loadingMore,
          'loadingMore',
          true,
        ),
        isA<HistoryState>().having(
          (HistoryState s) => s.items.length,
          'page 0 + page 1 count',
          2,
        ),
      ],
    );
  });
}
