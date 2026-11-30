import '../../domain/entities/client_profile.dart';

class ClientAccountSummaryModel extends ClientAccountSummary {
  const ClientAccountSummaryModel({
    required super.id,
    required super.numeroCuenta,
    required super.saldo,
    required super.estatus,
    required super.activa,
  });

  factory ClientAccountSummaryModel.fromJson(Map<String, Object?> json) {
    final Object? rawId = json['id'];
    final Object? rawSaldo = json['saldo'];
    double parsedSaldo = 0.0;
    if (rawSaldo is num) {
      parsedSaldo = rawSaldo.toDouble();
    } else if (rawSaldo is String) {
      parsedSaldo = double.tryParse(rawSaldo) ?? 0.0;
    }
    return ClientAccountSummaryModel(
      id: rawId is num ? rawId.toInt() : 0,
      numeroCuenta: json['numeroCuenta']?.toString() ?? '',
      saldo: parsedSaldo,
      estatus: json['estatus']?.toString() ?? 'ACTIVA',
      activa: json['activa'] is bool ? json['activa']! as bool : true,
    );
  }
}

class ClientProfileModel extends ClientProfile {
  const ClientProfileModel({
    required super.id,
    required super.nombre,
    super.segundoNombre,
    required super.apellidoPaterno,
    required super.apellidoMaterno,
    super.fechaNacimiento,
    required super.curp,
    required super.rfc,
    super.sexo,
    super.nacionalidad,
    super.estadoCivil,
    required super.correo,
    required super.telefonoMovil,
    super.telefonoAlternativo,
    required super.ocupacion,
    required super.empresa,
    required super.ingresoMensual,
    super.cuentas,
  });

  factory ClientProfileModel.fromJson(Map<String, Object?> json) {
    final Object? rawId = json['id'];
    final Object? rawIngreso = json['ingresoMensual'];
    double parsedIngreso = 0.0;
    if (rawIngreso is num) {
      parsedIngreso = rawIngreso.toDouble();
    } else if (rawIngreso is String) {
      parsedIngreso = double.tryParse(rawIngreso) ?? 0.0;
    }

    final List<ClientAccountSummary> parsedCuentas = <ClientAccountSummary>[];
    final Object? rawCuentas = json['cuentas'];
    if (rawCuentas is List<Object?>) {
      for (final Object? item in rawCuentas) {
        if (item is Map<String, Object?>) {
          parsedCuentas.add(ClientAccountSummaryModel.fromJson(item));
        }
      }
    }

    return ClientProfileModel(
      id: rawId is num ? rawId.toInt() : 0,
      nombre: json['nombre']?.toString() ?? '',
      segundoNombre: json['segundoNombre']?.toString(),
      apellidoPaterno: json['apellidoPaterno']?.toString() ?? '',
      apellidoMaterno: json['apellidoMaterno']?.toString() ?? '',
      fechaNacimiento: json['fechaNacimiento']?.toString(),
      curp: json['curp']?.toString() ?? '',
      rfc: json['rfc']?.toString() ?? '',
      sexo: json['sexo']?.toString(),
      nacionalidad: json['nacionalidad']?.toString() ?? 'MEX',
      estadoCivil: json['estadoCivil']?.toString() ?? 'SOLTERO',
      correo: json['correo']?.toString() ?? '',
      telefonoMovil: json['telefonoMovil']?.toString() ?? '',
      telefonoAlternativo: json['telefonoAlternativo']?.toString(),
      ocupacion: json['ocupacion']?.toString() ?? '',
      empresa: json['empresa']?.toString() ?? '',
      ingresoMensual: parsedIngreso,
      cuentas: parsedCuentas,
    );
  }
}

class ClientProfilePatchRequestModel {
  const ClientProfilePatchRequestModel(this.input);

  final ClientProfileUpdateInput input;

  Map<String, Object?> toJson() {
    final String cleanTelAlt = (input.telefonoAlternativo ?? '').trim();
    return <String, Object?>{
      'id': input.id,
      'correo': input.correo.trim().toLowerCase(),
      'telefonoMovil': input.telefonoMovil.trim(),
      if (cleanTelAlt.isNotEmpty) 'telefonoAlternativo': cleanTelAlt,
      'estadoCivil': input.estadoCivil.trim().toUpperCase(),
      'ocupacion': input.ocupacion.trim(),
      'empresa': input.empresa.trim(),
      'ingresoMensual': input.ingresoMensual,
    };
  }
}
