class ApiConstants {
  ApiConstants._();

  static const String baseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'https://core-bancario.onrender.com',
  );

  static const List<String> fallbackBaseUrls = <String>[
    'https://core-bancario.onrender.com',
    'http://localhost:8080',
    'http://172.16.12.141:8080',
    'http://10.0.2.2:8080',
    'http://192.168.137.1:8080',
  ];

  static const Duration connectTimeout = Duration(seconds: 15);
  static const Duration receiveTimeout = Duration(seconds: 30);

  static const String loginEndpoint = '/auth/login';
  static const String forceCloseEndpoint = '/auth/forzar-cierre-sesion';
  static const String verifyOtpEndpoint = '/auth/2fa/validar';
  static const String resendOtpEndpoint = '/auth/2fa/reenviar';
  static const String logoutEndpoint = '/auth/logout';
  static const String registerClientEndpoint = '/clientes';
  static const String consultClientEndpoint = '/clientes/consulta';
  static const String consultAccountsEndpoint = '/cuentas/consulta';
  static const String patchClientEndpoint = '/clientes';
  static const String catalogEstadosEndpoint = '/catalogos/estados';
  static const String catalogMunicipiosPorEstadoEndpoint =
      '/catalogos/estados/municipios';
  static const String catalogCodigoPostalEndpoint = '/catalogos/codigo-postal';
  static const String catalogCallesEndpoint = '/catalogos/calles';
  static const String sendRegistrationEmailCodeEndpoint =
      '/auth/registro/correo/enviar-codigo';
  static const String verifyRegistrationEmailCodeEndpoint =
      '/auth/registro/correo/validar-codigo';

  static const String catalogEndpoint = '/api/v1/productos/catalogo';
  static const String purchaseEndpoint = '/pagos-servicios';
  static const String verifyPurchaseEndpoint = '/pagos-servicios/consulta';
  static const String historyEndpoint = '/api/v1/historial/compras';
}
