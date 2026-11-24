import 'package:equatable/equatable.dart';

class RegistrationInput extends Equatable {
  const RegistrationInput({
    required this.nombre,
    this.segundoNombre,
    required this.apellidoPaterno,
    required this.apellidoMaterno,
    required this.fechaNacimiento,
    required this.curp,
    required this.rfc,
    required this.sexo,
    this.nacionalidad = 'MEX',
    required this.estadoCivil,
    required this.correo,
    required this.telefonoMovil,
    this.telefonoAlternativo,
    required this.ocupacion,
    required this.empresa,
    required this.ingresoMensual,
    required this.calle,
    required this.numeroExterior,
    this.numeroInterior,
    required this.colonia,
    required this.municipio,
    required this.estado,
    required this.codigoPostal,
    this.pais = 'MEX',
    required this.password,
    required this.pin,
  });

  final String nombre;
  final String? segundoNombre;
  final String apellidoPaterno;
  final String apellidoMaterno;
  final String fechaNacimiento;
  final String curp;
  final String rfc;
  final String sexo;
  final String nacionalidad;
  final String estadoCivil;
  final String correo;
  final String telefonoMovil;
  final String? telefonoAlternativo;
  final String ocupacion;
  final String empresa;
  final double ingresoMensual;
  final String calle;
  final String numeroExterior;
  final String? numeroInterior;
  final String colonia;
  final String municipio;
  final String estado;
  final String codigoPostal;
  final String pais;
  final String password;
  final String pin;

  @override
  List<Object?> get props => <Object?>[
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
        calle,
        numeroExterior,
        numeroInterior,
        colonia,
        municipio,
        estado,
        codigoPostal,
        pais,
      ];
}

class RegisteredClientResult extends Equatable {
  const RegisteredClientResult({
    required this.id,
    required this.nombre,
    required this.apellidoPaterno,
    required this.correo,
    required this.numeroCuenta,
    required this.saldoInicial,
  });

  final int id;
  final String nombre;
  final String apellidoPaterno;
  final String correo;
  final String numeroCuenta;
  final double saldoInicial;

  @override
  List<Object?> get props => <Object?>[
        id,
        nombre,
        apellidoPaterno,
        correo,
        numeroCuenta,
        saldoInicial,
      ];
}
