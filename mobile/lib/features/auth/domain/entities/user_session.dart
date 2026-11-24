import 'package:equatable/equatable.dart';

class UserSession extends Equatable {
  const UserSession({
    required this.token,
    required this.correo,
    required this.rol,
    required this.plataforma,
    this.clienteId,
  });

  final String token;
  final String correo;
  final String rol;
  final String plataforma;
  final int? clienteId;

  @override
  List<Object?> get props => <Object?>[token, correo, rol, plataforma, clienteId];
}
