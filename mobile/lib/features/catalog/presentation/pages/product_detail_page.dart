import 'package:flutter/material.dart';
import '../../domain/entities/product.dart';

class ProductDetailPage extends StatelessWidget {
  const ProductDetailPage({
    super.key,
    required this.product,
    required this.onBuyPressed,
  });

  final Product product;
  final VoidCallback onBuyPressed;

  @override
  Widget build(BuildContext context) {
    final String priceLabel = product.isFixedPrice
        ? '\$${product.precio.toStringAsFixed(2)} MXN'
        : 'Monto abierto (definido en checkout)';

    return Scaffold(
      appBar: AppBar(title: Text(product.producto)),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: <Widget>[
            Text(
              product.servicio,
              style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w600),
            ),
            const SizedBox(height: 8),
            Text(
              product.producto,
              style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 16),
            Text('Precio: $priceLabel'),
            const SizedBox(height: 8),
            Text(
              'ID Producto: ${product.idProducto} | ID Servicio: ${product.idServicio}',
            ),
            const SizedBox(height: 8),
            Text(
              'Referencia solicitada: ${product.tipoReferencia ?? 'Teléfono o contrato'}',
            ),
            if (product.legend != null && product.legend!.isNotEmpty) ...<Widget>[
              const SizedBox(height: 12),
              Text(product.legend!),
            ],
            const SizedBox(height: 24),
            ElevatedButton(
              key: const Key('detail_buy_button'),
              onPressed: onBuyPressed,
              child: const Text('Continuar a la compra'),
            ),
          ],
        ),
      ),
    );
  }
}
