import '../../domain/entities/product.dart';

class ProductModel extends Product {
  const ProductModel({
    required super.idProducto,
    required super.producto,
    required super.idServicio,
    required super.servicio,
    required super.precio,
    super.tipoReferencia,
    super.legend,
    super.activo,
  });

  factory ProductModel.fromJson(Map<String, Object?> json) {
    final Object? idProdRaw = json['idProducto'];
    final Object? idServRaw = json['idServicio'];
    final Object? precioRaw = json['precio'];

    double parsedPrice = 0;
    if (precioRaw is num) {
      parsedPrice = precioRaw.toDouble();
    } else if (precioRaw is String) {
      parsedPrice = double.tryParse(precioRaw) ?? 0;
    }

    return ProductModel(
      idProducto: idProdRaw is num ? idProdRaw.toInt() : 0,
      producto: (json['producto'] as String?) ?? '',
      idServicio: idServRaw is num ? idServRaw.toInt() : 0,
      servicio: (json['servicio'] as String?) ?? '',
      precio: parsedPrice,
      tipoReferencia: json['tipoReferencia'] as String?,
      legend: json['legend'] as String?,
      activo: (json['activo'] as bool?) ?? true,
    );
  }

  Map<String, Object?> toJson() {
    return <String, Object?>{
      'idProducto': idProducto,
      'producto': producto,
      'idServicio': idServicio,
      'servicio': servicio,
      'precio': precio.toStringAsFixed(2),
      'tipoReferencia': tipoReferencia,
      'legend': legend,
      'activo': activo,
    };
  }
}
