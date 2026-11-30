import 'package:equatable/equatable.dart';

class ClientAccountSummary extends Equatable {
  const ClientAccountSummary({
    required this.id,
    required this.numeroCuenta,
    required this.saldo,
    required this.estatus,
    required this.activa,
  });

  final int id;
  final String numeroCuenta;
  final double saldo;
  final String estatus;
  final bool activa;

  @override
  List<Object?> get props => <Object?>[
        id,
        numeroCuenta,
        saldo,
        estatus,
        activa,
      ];
}

class ClientProfile extends Equatable {
  const ClientProfile({
    required this.id,
    required this.nombre,
    this.segundoNombre,
    required this.apellidoPaterno,
    required this.apellidoMaterno,
    this.fechaNacimiento,
    required this.curp,
    required this.rfc,
    this.sexo,
    this.nacionalidad = 'MEX',
    this.estadoCivil = 'SOLTERO',
    required this.correo,
    required this.telefonoMovil,
    this.telefonoAlternativo,
    required this.ocupacion,
    required this.empresa,
    required this.ingresoMensual,
    this.cuentas = const <ClientAccountSummary>[],
  });

  final int id;
  final String nombre;
  final String? segundoNombre;
  final String apellidoPaterno;
  final String apellidoMaterno;
  final String? fechaNacimiento;
  final String curp;
  final String rfc;
  final String? sexo;
  final String nacionalidad;
  final String estadoCivil;
  final String correo;
  final String telefonoMovil;
  final String? telefonoAlternativo;
  final String ocupacion;
  final String empresa;
  final double ingresoMensual;
  final List<ClientAccountSummary> cuentas;

  String get fullName {
    return <String?>[nombre, segundoNombre, apellidoPaterno, apellidoMaterno]
        .where((String? p) => p != null && p.trim().isNotEmpty)
        .map((String? p) => p!.trim())
        .join(' ');
  }

  String get shortDisplayName {
    final String first =
        nombre.trim().split(RegExp(r'\s+')).firstOrNull ?? '';
    final String last =
        apellidoPaterno.trim().split(RegExp(r'\s+')).firstOrNull ?? '';
    final String combined = '$first $last'.trim();
    return combined.isNotEmpty ? combined : correo;
  }

  ClientAccountSummary? get activeAccount {
    if (cuentas.isEmpty) {
      return null;
    }
    for (final ClientAccountSummary c in cuentas) {
      if (c.activa) {
        return c;
      }
    }
    return cuentas.first;
  }

  @override
  List<Object?> get props => <Object?>[
        id,
        nombre,
        segundoNombre,
        apellidoPaterno,
        apellidoMaterno,
        fechaNacimiento,
        curp,
        rfc,
        sexo,
        nacionalidad,
        estadoCivil,
        correo,
        telefonoMovil,
        telefonoAlternativo,
        ocupacion,
        empresa,
        ingresoMensual,
        cuentas,
      ];
}

class ClientProfileUpdateInput extends Equatable {
  const ClientProfileUpdateInput({
    required this.id,
    required this.correo,
    required this.telefonoMovil,
    this.telefonoAlternativo,
    required this.estadoCivil,
    required this.ocupacion,
    required this.empresa,
    required this.ingresoMensual,
  });

  final int id;
  final String correo;
  final String telefonoMovil;
  final String? telefonoAlternativo;
  final String estadoCivil;
  final String ocupacion;
  final String empresa;
  final double ingresoMensual;

  @override
  List<Object?> get props => <Object?>[
        id,
        correo,
        telefonoMovil,
        telefonoAlternativo,
        estadoCivil,
        ocupacion,
        empresa,
        ingresoMensual,
      ];
}
