import 'package:equatable/equatable.dart';

abstract class PurchaseEvent extends Equatable {
  const PurchaseEvent();

  @override
  List<Object?> get props => const <Object?>[];
}

class PurchaseSubmittedEvent extends PurchaseEvent {
  const PurchaseSubmittedEvent({
    required this.numeroCuenta,
    required this.idServicio,
    required this.idProducto,
    required this.referencia,
    required this.monto,
    required this.pin,
    this.customIdDocumento,
  });

  final String numeroCuenta;
  final int idServicio;
  final int idProducto;
  final String referencia;
  final double monto;
  final String pin;
  final String? customIdDocumento;

  @override
  List<Object?> get props => <Object?>[
        numeroCuenta,
        idServicio,
        idProducto,
        referencia,
        monto,
        pin,
        customIdDocumento,
      ];
}

class PurchaseVerifyRequestedEvent extends PurchaseEvent {
  const PurchaseVerifyRequestedEvent({
    required this.idDocumento,
    this.numeroCuenta,
  });

  final String idDocumento;
  final String? numeroCuenta;

  @override
  List<Object?> get props => <Object?>[idDocumento, numeroCuenta];
}

class PurchaseResetEvent extends PurchaseEvent {
  const PurchaseResetEvent();
}
