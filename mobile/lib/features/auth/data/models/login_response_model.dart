import '../../domain/entities/auth_status.dart';
import '../../domain/entities/user_session.dart';

class PreAuthResponseModel extends PreAuthResult {
  const PreAuthResponseModel({
    required super.preAuthToken,
    required super.expiresIn,
    required super.mensaje,
  });

  factory PreAuthResponseModel.fromJson(Map<String, Object?> json) {
    final Object? expiresRaw = json['expiresIn'];
    final int expires = expiresRaw is num ? expiresRaw.toInt() : 300000;
    return PreAuthResponseModel(
      preAuthToken: (json['preAuthToken'] as String?) ?? '',
      expiresIn: expires,
      mensaje: (json['mensaje'] as String?) ?? 'Código enviado',
    );
  }
}

class LoginResponseModel extends UserSession {
  const LoginResponseModel({
    required super.token,
    required super.correo,
    required super.rol,
    required super.plataforma,
    super.clienteId,
    super.nombre,
    super.apellidoPaterno,
  });

  factory LoginResponseModel.fromJson(Map<String, Object?> json) {
    final Object? clienteRaw = json['clienteId'];
    return LoginResponseModel(
      token: (json['token'] as String?) ?? '',
      correo: (json['correo'] as String?) ?? '',
      rol: (json['rol'] as String?) ?? 'ROLE_CLIENTE',
      plataforma: (json['plataforma'] as String?) ?? 'MOBILE',
      clienteId: clienteRaw is num ? clienteRaw.toInt() : null,
      nombre: json['nombre'] as String?,
      apellidoPaterno: json['apellidoPaterno'] as String?,
    );
  }

  Map<String, Object?> toJson() {
    return <String, Object?>{
      'token': token,
      'correo': correo,
      'rol': rol,
      'plataforma': plataforma,
      'clienteId': clienteId,
      if (nombre != null) 'nombre': nombre,
      if (apellidoPaterno != null) 'apellidoPaterno': apellidoPaterno,
    };
  }
}
