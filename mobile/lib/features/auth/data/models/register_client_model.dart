import '../../domain/entities/registration_data.dart';

class RegisterClientRequestModel {
  const RegisterClientRequestModel(this.input);

  final RegistrationInput input;

  Map<String, Object?> toJson() {
    final String cleanSegundo = (input.segundoNombre ?? '').trim();
    final String cleanTelAlt = (input.telefonoAlternativo ?? '').trim();
    final String cleanNumInt = (input.numeroInterior ?? '').trim();

    final Map<String, Object?> domicilioJson = <String, Object?>{
      'calle': input.calle.trim(),
      'numeroExterior': input.numeroExterior.trim(),
      if (cleanNumInt.isNotEmpty) 'numeroInterior': cleanNumInt,
      'colonia': input.colonia.trim(),
      'municipio': input.municipio.trim(),
      'estado': input.estado.trim(),
      'codigoPostal': input.codigoPostal.trim(),
      'pais': input.pais.trim().toUpperCase(),
    };

    return <String, Object?>{
      'nombre': input.nombre.trim(),
      if (cleanSegundo.isNotEmpty) 'segundoNombre': cleanSegundo,
      'apellidoPaterno': input.apellidoPaterno.trim(),
      'apellidoMaterno': input.apellidoMaterno.trim(),
      'fechaNacimiento': input.fechaNacimiento.trim(),
      'curp': input.curp.trim().toUpperCase(),
      'rfc': input.rfc.trim().toUpperCase(),
      'sexo': input.sexo.trim().toUpperCase(),
      'nacionalidad': input.nacionalidad.trim().toUpperCase(),
      'estadoCivil': input.estadoCivil.trim().toUpperCase(),
      'correo': input.correo.trim().toLowerCase(),
      'telefonoMovil': input.telefonoMovil.trim(),
      if (cleanTelAlt.isNotEmpty) 'telefonoAlternativo': cleanTelAlt,
      'ocupacion': input.ocupacion.trim(),
      'empresa': input.empresa.trim(),
      'ingresoMensual': input.ingresoMensual,
      'domicilio': domicilioJson,
      'password': input.password,
      'pin': input.pin.trim(),
    };
  }
}

class RegisteredClientResponseModel extends RegisteredClientResult {
  const RegisteredClientResponseModel({
    required super.id,
    required super.nombre,
    required super.apellidoPaterno,
    required super.correo,
    required super.numeroCuenta,
    required super.saldoInicial,
  });

  factory RegisteredClientResponseModel.fromJson(Map<String, Object?> json) {
    final Object? rawDatos = json['datos'];
    final Map<String, Object?> datos = rawDatos is Map<String, Object?>
        ? rawDatos
        : json;

    String accountNum = '';
    double balance = 0.0;
    final Object? rawCuentas = datos['cuentas'];
    if (rawCuentas is List<Object?> && rawCuentas.isNotEmpty) {
      final Object? first = rawCuentas.first;
      if (first is Map<String, Object?>) {
        accountNum = first['numeroCuenta']?.toString() ?? '';
        final Object? rawSaldo = first['saldo'];
        if (rawSaldo is num) {
          balance = rawSaldo.toDouble();
        } else if (rawSaldo is String) {
          balance = double.tryParse(rawSaldo) ?? 0.0;
        }
      }
    }

    final Object? rawId = datos['id'];
    final int id = rawId is num ? rawId.toInt() : 0;

    return RegisteredClientResponseModel(
      id: id,
      nombre: datos['nombre']?.toString() ?? '',
      apellidoPaterno: datos['apellidoPaterno']?.toString() ?? '',
      correo: datos['correo']?.toString() ?? '',
      numeroCuenta: accountNum,
      saldoInicial: balance,
    );
  }
}
