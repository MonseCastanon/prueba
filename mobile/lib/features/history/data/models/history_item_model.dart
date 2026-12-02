import '../../domain/entities/purchase_record.dart';

class HistoryItemModel extends PurchaseRecord {
  const HistoryItemModel({
    required super.idTransaccion,
    required super.referenciaEnmascarada,
    required super.monto,
    required super.fechaEnvio,
    required super.idProducto,
    required super.descripcionProducto,
    super.autorizacionProveedor,
    super.estado = 'EXITOSA',
    super.legend,
  });

  factory HistoryItemModel.fromJson(Map<String, Object?> json) {
    final Object? montoRaw = json['monto'];
    final Object? prodRaw = json['idProducto'];

    double parsedMonto = 0;
    if (montoRaw is num) {
      parsedMonto = montoRaw.toDouble();
    } else if (montoRaw is String) {
      parsedMonto = double.tryParse(montoRaw) ?? 0;
    }

    return HistoryItemModel(
      idTransaccion: (json['idTransaccion'] as String?) ?? '',
      referenciaEnmascarada: (json['referenciaEnmascarada'] as String?) ?? '',
      monto: parsedMonto,
      fechaEnvio: (json['fechaEnvio'] as String?) ?? '',
      idProducto: prodRaw is num ? prodRaw.toInt() : 0,
      descripcionProducto: (json['descripcionProducto'] as String?) ?? '',
      autorizacionProveedor: json['autorizacionProveedor'] as String?,
      estado: (json['estado'] as String?) ?? 'EXITOSA',
      legend: json['legend'] as String?,
    );
  }
}
