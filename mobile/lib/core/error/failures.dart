import 'package:equatable/equatable.dart';

abstract class Failure extends Equatable {
  const Failure(this.message);

  final String message;

  @override
  List<Object?> get props => <Object?>[message];
}

class NetworkFailure extends Failure {
  const NetworkFailure([
    super.message = 'Tiempo de espera agotado o sin conexión de red.',
  ]);
}

class UnauthorizedFailure extends Failure {
  const UnauthorizedFailure([
    super.message = 'Credenciales inválidas o sesión expirada.',
  ]);
}

class SessionConflictFailure extends Failure {
  const SessionConflictFailure({
    required this.plataforma,
    required this.fecha,
    required String message,
  }) : super(message);

  final String plataforma;
  final String fecha;

  @override
  List<Object?> get props => <Object?>[plataforma, fecha, message];
}

class OtpFailure extends Failure {
  const OtpFailure(super.message, {this.code});

  final String? code;

  @override
  List<Object?> get props => <Object?>[message, code];
}

class ServerFailure extends Failure {
  const ServerFailure([
    super.message = 'Error procesando la solicitud en el servidor.',
  ]);
}
