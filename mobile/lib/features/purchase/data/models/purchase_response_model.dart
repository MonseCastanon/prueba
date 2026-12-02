import '../../domain/entities/transaction_result.dart';

class PurchaseResponseModel extends TransactionResult {
  const PurchaseResponseModel({
    required super.idTransaccion,
    required super.idDocumento,
    required super.upc,
    required super.numeroCuenta,
    required super.idProducto,
    required super.idServicio,
    required super.referencia,
    required super.monto,
    required super.estado,
    required super.mensaje,
    required super.fecha,
    super.numAutorizacion,
    super.idTx,
    super.legend,
  });

  factory PurchaseResponseModel.fromJson(Map<String, Object?> json) {
    final Object? prodRaw = json['idProducto'];
    final Object? servRaw = json['idServicio'];
    final Object? montoRaw = json['monto'];

    double parsedMonto = 0;
    if (montoRaw is num) {
      parsedMonto = montoRaw.toDouble();
    } else if (montoRaw is String) {
      parsedMonto = double.tryParse(montoRaw) ?? 0;
    }

    return PurchaseResponseModel(
      idTransaccion: (json['idTransaccion'] as String?) ?? '',
      idDocumento: (json['idDocumento'] as String?) ?? '',
      upc: (json['upc'] as String?) ?? '',
      numeroCuenta: (json['numeroCuenta'] as String?) ?? '',
      idProducto: prodRaw is num ? prodRaw.toInt() : 0,
      idServicio: servRaw is num ? servRaw.toInt() : 0,
      referencia: (json['referencia'] as String?) ?? '',
      monto: parsedMonto,
      estado: (json['estado'] as String?) ?? 'PENDIENTE',
      mensaje: (json['mensaje'] as String?) ?? '',
      fecha: (json['fecha'] as String?) ?? '',
      numAutorizacion: json['numAutorizacion'] as String?,
      idTx: json['idTx'] as String?,
      legend: json['legend'] as String?,
    );
  }
}
