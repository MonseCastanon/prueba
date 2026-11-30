import 'package:equatable/equatable.dart';

class Product extends Equatable {
  const Product({
    required this.idProducto,
    required this.producto,
    required this.idServicio,
    required this.servicio,
    required this.precio,
    this.tipoReferencia,
    this.legend,
    this.activo = true,
  });

  final int idProducto;
  final String producto;
  final int idServicio;
  final String servicio;
  final double precio;
  final String? tipoReferencia;
  final String? legend;
  final bool activo;

  bool get isFixedPrice => precio > 0;

  @override
  List<Object?> get props => <Object?>[
        idProducto,
        producto,
        idServicio,
        servicio,
        precio,
        tipoReferencia,
        legend,
        activo,
      ];
}
