import 'package:dio/dio.dart';
import 'package:ecommerce_mobile/app.dart';
import 'package:ecommerce_mobile/core/di/injection_container.dart';
import 'package:ecommerce_mobile/features/auth/presentation/bloc/auth_bloc.dart';
import 'package:ecommerce_mobile/features/auth/presentation/bloc/auth_event.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import '../core/core_layers_test.dart';
import 'features_bloc_and_data_test.dart';

void main() {
  testWidgets(
    'Recorrido integral de UI: Login -> 2FA -> Catálogo -> Detalle -> Checkout con PIN -> Comprobante -> Historial -> Logout',
    (WidgetTester tester) async {
      final Dio fakeDio = createFakeDio((RequestOptions options) {
        if (options.path == '/auth/login') {
          return ResponseBody.fromString(
            '{"preAuthToken":"pre-ui","expiresIn":300000,"mensaje":"Código enviado"}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        }
        if (options.path == '/auth/2fa/validar') {
          return ResponseBody.fromString(
            '{"token":"jwt-ui","correo":"ana@empresa.com","rol":"ROLE_CLIENTE","plataforma":"MOBILE","clienteId":10}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        }
        if (options.path == '/api/v1/productos/catalogo') {
          return ResponseBody.fromString(
            '{"codigo":0,"mensaje":"OK","claveEstado":"OK","totalRegistros":1,"productos":['
            '{"idProducto":101,"producto":"Recarga Telcel 100","idServicio":1,"servicio":"Telefonía","precio":"100.00","legend":"Vigencia 30 días"}'
            ']}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        }
        if (options.path == '/pagos-servicios') {
          return ResponseBody.fromString(
            '{"status":200,"mensaje":"OK","datos":{"idTransaccion":"tx-ui-1","idDocumento":"DOC-UI-1","upc":"U100","numeroCuenta":"****2384","idProducto":101,"idServicio":1,"referencia":"******5678","monto":100.0,"estado":"EXITOSA","mensaje":"Compra aprobada","numAutorizacion":"AUTH-555","fecha":"2026-01-01T12:00:00Z"}}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        }
        if (options.path == '/api/v1/historial/compras') {
          return ResponseBody.fromString(
            '{"status":200,"mensaje":"OK","datos":{"contenido":[{"idTransaccion":"tx-ui-1","referenciaEnmascarada":"******5678","monto":100.0,"fechaEnvio":"2026-01-01 12:00","autorizacionProveedor":"AUTH-555","idProducto":101,"descripcionProducto":"Recarga Telcel 100"}],"pagina":0,"tamano":10,"totalElementos":1,"totalPaginas":1}}',
            200,
            headers: <String, List<String>>{
              Headers.contentTypeHeader: <String>[Headers.jsonContentType],
            },
          );
        }
        return ResponseBody.fromString('', 204);
      });

      await initDependencies(
        customStoragePort: InMemoryStoragePort(),
        customDio: fakeDio,
      );
      sl<AuthBloc>().add(const AuthCheckRequestedEvent());

      await tester.pumpWidget(const EcommerceApp());
      await tester.pumpAndSettle();

      // 1. LoginPage
      expect(find.text('Inicie sesión con su cuenta'), findsOneWidget);
      await tester.enterText(
        find.byKey(const Key('login_email_field')),
        'ana@empresa.com',
      );
      await tester.enterText(
        find.byKey(const Key('login_password_field')),
        'Password123',
      );
      await tester.tap(find.byKey(const Key('login_submit_button')));
      await tester.pumpAndSettle();

      // 2. OtpVerificationPage
      expect(find.text('Verificación 2FA'), findsOneWidget);
      await tester.enterText(
        find.byKey(const Key('otp_code_field')),
        '123456',
      );
      await tester.tap(find.byKey(const Key('otp_verify_button')));
      await tester.pumpAndSettle();

      // 3. CatalogPage
      expect(find.text('Recarga Telcel 100'), findsOneWidget);

      // Abrir Detalle
      await tester.tap(find.text('Detalle'));
      await tester.pumpAndSettle();
      expect(find.text('Vigencia 30 días'), findsOneWidget);

      // Ir a Checkout desde Detalle
      await tester.tap(find.byKey(const Key('detail_buy_button')));
      await tester.pumpAndSettle();

      // 4. CheckoutPage
      expect(find.text('Confirmar Compra'), findsOneWidget);
      await tester.enterText(
        find.byKey(const Key('checkout_reference_field')),
        '5512345678',
      );
      await tester.enterText(
        find.byKey(const Key('checkout_pin_field')),
        '1234',
      );
      await tester.tap(find.byKey(const Key('checkout_submit_button')));
      await tester.pumpAndSettle();

      // 5. TransactionResultPage
      expect(find.text('Estado: EXITOSA'), findsOneWidget);
      expect(find.text('Autorización: AUTH-555'), findsOneWidget);
      await tester.tap(find.byKey(const Key('result_back_catalog_button')));
      await tester.pumpAndSettle();

      // 6. Ir a pestaña Historial
      await tester.tap(find.text('Historial'));
      await tester.pumpAndSettle();
      expect(find.textContaining('AUTH-555'), findsOneWidget);

      // 7. Cerrar sesión
      await tester.tap(find.byKey(const Key('appbar_logout_button')));
      await tester.pumpAndSettle();
      expect(find.text('Inicie sesión con su cuenta'), findsOneWidget);
    },
  );
}
