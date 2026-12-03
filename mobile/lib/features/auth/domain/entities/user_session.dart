import 'package:equatable/equatable.dart';

class UserSession extends Equatable {
  const UserSession({
    required this.token,
    required this.correo,
    required this.rol,
    required this.plataforma,
    this.clienteId,
    this.nombre,
    this.apellidoPaterno,
  });

  final String token;
  final String correo;
  final String rol;
  final String plataforma;
  final int? clienteId;
  final String? nombre;
  final String? apellidoPaterno;

  String get displayShortName {
    final String firstName =
        (nombre ?? '').trim().split(RegExp(r'\s+')).firstOrNull ?? '';
    final String firstLastName =
        (apellidoPaterno ?? '').trim().split(RegExp(r'\s+')).firstOrNull ?? '';
    final String combined = '$firstName $firstLastName'.trim();
    return combined.isNotEmpty ? combined : correo;
  }

  @override
  List<Object?> get props => <Object?>[
        token,
        correo,
        rol,
        plataforma,
        clienteId,
        nombre,
        apellidoPaterno,
      ];
}
