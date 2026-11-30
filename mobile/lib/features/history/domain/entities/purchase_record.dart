import 'package:equatable/equatable.dart';

class PurchaseRecord extends Equatable {
  const PurchaseRecord({
    required this.idTransaccion,
    required this.referenciaEnmascarada,
    required this.monto,
    required this.fechaEnvio,
    required this.idProducto,
    required this.descripcionProducto,
    this.autorizacionProveedor,
    this.estado = 'EXITOSA',
  });

  final String idTransaccion;
  final String referenciaEnmascarada;
  final double monto;
  final String fechaEnvio;
  final int idProducto;
  final String descripcionProducto;
  final String? autorizacionProveedor;
  final String estado;

  @override
  List<Object?> get props => <Object?>[
        idTransaccion,
        referenciaEnmascarada,
        monto,
        fechaEnvio,
        idProducto,
        descripcionProducto,
        autorizacionProveedor,
        estado,
      ];
}

class PurchaseHistoryPage extends Equatable {
  const PurchaseHistoryPage({
    required this.items,
    required this.page,
    required this.totalPages,
    required this.totalElements,
  });

  final List<PurchaseRecord> items;
  final int page;
  final int totalPages;
  final int totalElements;

  bool get hasMore => page + 1 < totalPages;

  @override
  List<Object?> get props => <Object?>[items, page, totalPages, totalElements];
}
