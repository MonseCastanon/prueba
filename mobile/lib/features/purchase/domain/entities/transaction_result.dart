import 'package:equatable/equatable.dart';

class TransactionResult extends Equatable {
  const TransactionResult({
    required this.idTransaccion,
    required this.idDocumento,
    required this.upc,
    required this.numeroCuenta,
    required this.idProducto,
    required this.idServicio,
    required this.referencia,
    required this.monto,
    required this.estado,
    required this.mensaje,
    required this.fecha,
    this.numAutorizacion,
    this.idTx,
    this.legend,
  });

  final String idTransaccion;
  final String idDocumento;
  final String upc;
  final String numeroCuenta;
  final int idProducto;
  final int idServicio;
  final String referencia;
  final double monto;
  final String estado;
  final String mensaje;
  final String fecha;
  final String? numAutorizacion;
  final String? idTx;
  final String? legend;

  bool get isSuccess => estado == 'EXITOSA';
  bool get isPending => estado == 'PENDIENTE' || estado == 'INCIERTA';

  @override
  List<Object?> get props => <Object?>[
        idTransaccion,
        idDocumento,
        upc,
        numeroCuenta,
        idProducto,
        idServicio,
        referencia,
        monto,
        estado,
        mensaje,
        fecha,
        numAutorizacion,
        idTx,
        legend,
      ];
}
