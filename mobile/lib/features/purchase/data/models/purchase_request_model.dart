class PurchaseRequestModel {
  const PurchaseRequestModel({
    required this.numeroCuenta,
    required this.idServicio,
    required this.idProducto,
    required this.idDocumento,
    required this.referencia,
    required this.monto,
    required this.pin,
  });

  final String numeroCuenta;
  final int idServicio;
  final int idProducto;
  final String idDocumento;
  final String referencia;
  final double monto;
  final String pin;

  Map<String, Object?> toJson() {
    return <String, Object?>{
      'numeroCuenta': numeroCuenta.trim(),
      'idServicio': idServicio,
      'idProducto': idProducto,
      'idDocumento': idDocumento.trim(),
      'referencia': referencia.trim(),
      'monto': monto,
      'pin': pin.trim(),
    };
  }
}
