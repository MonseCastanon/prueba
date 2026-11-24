import 'package:flutter/material.dart';
import '../../../../core/constants/app_colors.dart';
import '../../domain/entities/transaction_result.dart';

class TransactionResultPage extends StatelessWidget {
  const TransactionResultPage({
    super.key,
    required this.result,
    required this.onBackToCatalog,
  });

  final TransactionResult result;
  final VoidCallback onBackToCatalog;

  @override
  Widget build(BuildContext context) {
    final Color statusColor = result.isSuccess
        ? AppColors.success
        : (result.isPending ? AppColors.warning : AppColors.danger);

    return Scaffold(
      appBar: AppBar(title: const Text('Comprobante de Transacción')),
      body: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: <Widget>[
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: statusColor.withValues(alpha: 0.12),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Text(
                'Estado: ${result.estado}',
                style: TextStyle(
                  fontSize: 18,
                  fontWeight: FontWeight.bold,
                  color: statusColor,
                ),
              ),
            ),
            const SizedBox(height: 16),
            Text(result.mensaje),
            const Divider(height: 28),
            Text('IDDocumento: ${result.idDocumento}'),
            const SizedBox(height: 6),
            Text('Cuenta: ${result.numeroCuenta}'),
            const SizedBox(height: 6),
            Text('Referencia: ${result.referencia}'),
            const SizedBox(height: 6),
            Text('Monto: \$${result.monto.toStringAsFixed(2)} MXN'),
            if (result.numAutorizacion != null) ...<Widget>[
              const SizedBox(height: 6),
              Text('Autorización: ${result.numAutorizacion}'),
            ],
            const SizedBox(height: 24),
            ElevatedButton(
              key: const Key('result_back_catalog_button'),
              onPressed: onBackToCatalog,
              child: const Text('Volver al Catálogo'),
            ),
          ],
        ),
      ),
    );
  }
}
