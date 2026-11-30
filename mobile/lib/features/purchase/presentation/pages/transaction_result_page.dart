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

  Widget _buildDetailTile({
    required String label,
    required String value,
    bool highlight = false,
  }) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
      margin: const EdgeInsets.only(bottom: 10),
      decoration: BoxDecoration(
        color: highlight ? AppColors.primarySoft : AppColors.surfaceSubtle,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(
          color: highlight ? AppColors.primaryBorder : AppColors.borderSubtle,
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: <Widget>[
          Text(
            label.toUpperCase(),
            style: const TextStyle(
              fontSize: 10.5,
              fontWeight: FontWeight.w700,
              letterSpacing: 0.7,
              color: AppColors.textSecondary,
            ),
          ),
          const SizedBox(height: 3),
          Text(
            value,
            style: TextStyle(
              fontSize: 14,
              fontWeight: FontWeight.w700,
              color: highlight ? AppColors.primary : AppColors.textPrimary,
            ),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final Color headerColor = result.isSuccess
        ? AppColors.primary
        : (result.isPending ? AppColors.navyDark : AppColors.danger);

    final IconData statusIcon = result.isSuccess
        ? Icons.check_circle_outline
        : (result.isPending ? Icons.schedule_outlined : Icons.cancel_outlined);

    return Scaffold(
      appBar: AppBar(title: const Text('Comprobante de Transacción')),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(20),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 640),
            child: Card(
              clipBehavior: Clip.antiAlias,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: <Widget>[
                  Container(
                    color: headerColor,
                    padding: const EdgeInsets.all(22),
                    child: Column(
                      children: <Widget>[
                        Container(
                          width: 52,
                          height: 52,
                          decoration: BoxDecoration(
                            color: Colors.white.withValues(alpha: 0.18),
                            shape: BoxShape.circle,
                          ),
                          child: Icon(
                            statusIcon,
                            color: Colors.white,
                            size: 30,
                          ),
                        ),
                        const SizedBox(height: 12),
                        Text(
                          'Estado: ${result.estado}',
                          style: const TextStyle(
                            fontSize: 20,
                            fontWeight: FontWeight.w800,
                            color: Colors.white,
                          ),
                        ),
                        const SizedBox(height: 6),
                        Text(
                          result.mensaje,
                          textAlign: TextAlign.center,
                          style: const TextStyle(
                            fontSize: 14,
                            color: Colors.white,
                          ),
                        ),
                      ],
                    ),
                  ),
                  Container(
                    color: AppColors.surfaceSubtle,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 20,
                      vertical: 16,
                    ),
                    child: Column(
                      children: <Widget>[
                        const Text(
                          'MONTO DE LA OPERACIÓN',
                          style: TextStyle(
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                            letterSpacing: 1.0,
                            color: AppColors.textSecondary,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          'Monto: \$${result.monto.toStringAsFixed(2)} MXN',
                          style: const TextStyle(
                            fontSize: 22,
                            fontWeight: FontWeight.w800,
                            color: AppColors.textPrimary,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const Divider(height: 1, color: AppColors.border),
                  Padding(
                    padding: const EdgeInsets.all(20),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: <Widget>[
                        const Text(
                          'DETALLE DEL COMPROBANTE',
                          style: TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.w700,
                            letterSpacing: 1.0,
                            color: AppColors.textSecondary,
                          ),
                        ),
                        const SizedBox(height: 12),
                        _buildDetailTile(
                          label: 'IDDocumento (Idempotencia)',
                          value: 'IDDocumento: ${result.idDocumento}',
                        ),
                        _buildDetailTile(
                          label: 'Cuenta de cargo',
                          value: 'Cuenta: ${result.numeroCuenta}',
                        ),
                        _buildDetailTile(
                          label: 'Referencia del servicio',
                          value: 'Referencia: ${result.referencia}',
                        ),
                        if (result.numAutorizacion != null)
                          _buildDetailTile(
                            label: 'Folio / Autorización',
                            value: 'Autorización: ${result.numAutorizacion}',
                            highlight: true,
                          ),
                        const SizedBox(height: 10),
                        ElevatedButton(
                          key: const Key('result_back_catalog_button'),
                          onPressed: onBackToCatalog,
                          child: const Text('Volver al Catálogo'),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
