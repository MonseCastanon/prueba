import 'package:dio/dio.dart';
import 'package:ecommerce_mobile/app.dart';
import 'package:ecommerce_mobile/core/di/injection_container.dart';
import 'package:ecommerce_mobile/core/error/exceptions.dart';
import 'package:ecommerce_mobile/features/auth/data/datasources/auth_remote_data_source.dart';
import 'package:ecommerce_mobile/features/auth/data/models/login_request_model.dart';
import 'package:ecommerce_mobile/features/auth/presentation/bloc/auth_bloc.dart';
import 'package:ecommerce_mobile/features/auth/presentation/bloc/auth_event.dart';
import 'package:ecommerce_mobile/features/catalog/data/datasources/catalog_remote_data_source.dart';
import 'package:ecommerce_mobile/features/history/data/datasources/history_remote_data_source.dart';
import 'package:ecommerce_mobile/features/purchase/data/datasources/purchase_remote_data_source.dart';
import 'package:ecommerce_mobile/features/purchase/data/models/purchase_request_model.dart';
import 'package:ecommerce_mobile/features/purchase/data/models/purchase_response_model.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import '../core/core_layers_test.dart';
import '../features/features_bloc_and_data_test.dart';

ResponseBody _json(String body, int status) {
  return ResponseBody.fromString(
    body,
    status,
    headers: <String, List<String>>{
      Headers.contentTypeHeader: <String>[Headers.jsonContentType],
    },
  );
}

Dio _dioConEstado(int status, String body) {
  return createFakeDio((RequestOptions options) => _json(body, status));
}

Dio _dioConTimeout() {
  return createFakeDio((RequestOptions options) {
    throw DioException(
      requestOptions: options,
      type: DioExceptionType.receiveTimeout,
    );
  });
}

const LoginRequestModel _login = LoginRequestModel(
  correo: 'ana@empresa.com',
  password: 'Password123!',
);

const PurchaseRequestModel _compra = PurchaseRequestModel(
  numeroCuenta: '9080123456789012',
  idServicio: 1,
  idProducto: 101,
  idDocumento: 'DOC-12345678',
  referencia: '5512345678',
  monto: 100,
  pin: '1234',
);

void main() {
  group('Integración Móvil: errores HTTP simulados sobre la capa de datos', () {
    final List<(int, String, Matcher)> casos = <(int, String, Matcher)>[
      (400, '{"mensaje":"Datos inválidos"}', isA<OtpException>()),
      (401, '{"mensaje":"Credenciales inválidas"}', isA<UnauthorizedException>()),
      (403, '{"mensaje":"Acceso denegado"}', isA<ForbiddenException>()),
      (
        409,
        '{"plataforma":"WEB","fecha":"2026-01-01T10:00:00Z","mensaje":"Sesión activa"}',
        isA<SessionConflictException>(),
      ),
      (500, '{"mensaje":"Error interno"}', isA<ServerException>()),
    ];

    for (final (int, String, Matcher) caso in casos) {
      test('login traduce HTTP ${caso.$1} a la excepción de dominio esperada', () async {
        final AuthRemoteDataSourceImpl remote =
            AuthRemoteDataSourceImpl(_dioConEstado(caso.$1, caso.$2));

        await expectLater(remote.login(_login), throwsA(caso.$3));
      });
    }

    test('403 conserva el código de estado y un mensaje seguro', () async {
      final AuthRemoteDataSourceImpl remote =
          AuthRemoteDataSourceImpl(_dioConEstado(403, '{}'));

      try {
        await remote.login(_login);
        fail('debía lanzar ForbiddenException');
      } on ForbiddenException catch (e) {
        expect(e.statusCode, 403);
        expect(e.message, contains('privilegios'));
      }
    });

    test('un timeout se traduce a NetworkTimeoutException en todos los orígenes de datos', () async {
      final Dio dio = _dioConTimeout();

      await expectLater(
        AuthRemoteDataSourceImpl(dio).login(_login),
        throwsA(isA<NetworkTimeoutException>()),
      );
      await expectLater(
        AuthRemoteDataSourceImpl(dio).resendOtp('pre'),
        throwsA(isA<NetworkTimeoutException>()),
      );
      await expectLater(
        CatalogRemoteDataSourceImpl(dio).fetchCatalog(),
        throwsA(isA<NetworkTimeoutException>()),
      );
      await expectLater(
        HistoryRemoteDataSourceImpl(dio).fetchSuccessfulHistory(),
        throwsA(isA<NetworkTimeoutException>()),
      );
      await expectLater(
        PurchaseRemoteDataSourceImpl(dio).executePurchase(_compra),
        throwsA(isA<NetworkTimeoutException>()),
      );
    });

    test('un 422 de compra devuelve el resultado REVERSADA del servidor en lugar de fallar', () async {
      final PurchaseRemoteDataSourceImpl remote = PurchaseRemoteDataSourceImpl(
        _dioConEstado(
          422,
          '{"status":422,"mensaje":"Saldo insuficiente","datos":{"idTransaccion":"tx-1","idDocumento":"DOC-12345678","estado":"REVERSADA","mensaje":"Saldo insuficiente","monto":100.0}}',
        ),
      );

      final PurchaseResponseModel resultado = await remote.executePurchase(_compra);

      expect(resultado.estado, 'REVERSADA');
      expect(resultado.idDocumento, 'DOC-12345678');
    });
  });

  group('Integración Móvil: UI con backend simulado', () {
    Future<void> iniciarApp(WidgetTester tester, Dio dio) async {
      await initDependencies(customStoragePort: InMemoryStoragePort(), customDio: dio);
      sl<AuthBloc>().add(const AuthCheckRequestedEvent());
      await tester.pumpWidget(const EcommerceApp());
      await tester.pumpAndSettle();
    }

    Future<void> enviarLogin(WidgetTester tester) async {
      await tester.enterText(find.byKey(const Key('login_email_field')), 'ana@empresa.com');
      await tester.enterText(find.byKey(const Key('login_password_field')), 'Password123!');
      await tester.tap(find.byKey(const Key('login_submit_button')));
      await tester.pumpAndSettle();
    }

    testWidgets('credenciales inválidas (401) muestran el mensaje del servidor sin cerrar la app', (WidgetTester tester) async {
      await iniciarApp(tester, _dioConEstado(401, '{"mensaje":"Credenciales inválidas"}'));

      await enviarLogin(tester);

      expect(find.text('Credenciales inválidas'), findsOneWidget);
      expect(find.byKey(const Key('login_submit_button')), findsOneWidget);
    });

    testWidgets('timeout de red durante el login muestra un error amigable', (WidgetTester tester) async {
      await iniciarApp(tester, _dioConTimeout());

      await enviarLogin(tester);

      expect(find.textContaining('Tiempo de espera agotado'), findsOneWidget);
    });

    testWidgets('error 500 durante el login muestra el error sin colapsar', (WidgetTester tester) async {
      await iniciarApp(tester, _dioConEstado(500, '{"mensaje":"Error interno del servidor"}'));

      await enviarLogin(tester);

      expect(find.text('Error interno del servidor'), findsOneWidget);
    });

    testWidgets('409 en el login abre el diálogo de sesión activa y permite cancelarlo', (WidgetTester tester) async {
      await iniciarApp(
        tester,
        _dioConEstado(
          409,
          '{"plataforma":"WEB","fecha":"2026-01-01T10:00:00Z","mensaje":"Ya existe una sesión activa"}',
        ),
      );

      await enviarLogin(tester);

      expect(find.text('Sesión activa detectada'), findsOneWidget);
      await tester.tap(find.text('Cancelar'));
      await tester.pumpAndSettle();
      expect(find.text('Sesión activa detectada'), findsNothing);
    });
  });
}
