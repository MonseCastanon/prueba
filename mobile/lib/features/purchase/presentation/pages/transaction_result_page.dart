import 'package:flutter/material.dart';
import '../../../../core/constants/app_colors.dart';
import '../../domain/entities/transaction_result.dart';

class TransactionResultPage extends StatefulWidget {
  const TransactionResultPage({
    super.key,
    required this.result,
    required this.onBackToCatalog,
    this.productLegend,
  });

  final TransactionResult result;
  final VoidCallback onBackToCatalog;
  final String? productLegend;

  @override
  State<TransactionResultPage> createState() => _TransactionResultPageState();
}

class _TransactionResultPageState extends State<TransactionResultPage> {
  bool _modalShown = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted || _modalShown) {
        return;
      }
      _modalShown = true;
      _showReceiptEmailModal();
    });
  }

  String? get _effectiveLegend {
    final String? fromResult = widget.result.legend?.trim();
    if (fromResult != null && fromResult.isNotEmpty) {
      return fromResult;
    }
    final String? fromProduct = widget.productLegend?.trim();
    if (fromProduct != null && fromProduct.isNotEmpty) {
      return fromProduct;
    }
    return null;
  }

  Future<void> _showReceiptEmailModal() async {
    final TransactionResult res = widget.result;
    final String? legend = _effectiveLegend;
    await showDialog<void>(
      context: context,
      builder: (BuildContext dialogContext) {
        return AlertDialog(
          key: const Key('receipt_email_modal'),
          icon: const Icon(
            Icons.mark_email_read_outlined,
            color: AppColors.primary,
            size: 36,
          ),
          title: const Text(
            'Comprobante enviado al correo',
            textAlign: TextAlign.center,
          ),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: <Widget>[
              Text(
                res.isSuccess
                    ? 'Tu comprobante de pago fue enviado correctamente a tu correo electrónico.'
                    : 'Tu comprobante de pago (En proceso) fue enviado correctamente a tu correo electrónico.',
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 12),
              Text(
                'IDDocumento: ${res.idDocumento}\n'
                'Estatus: ${res.isSuccess ? 'EXITOSA' : 'EN PROCESO'}',
                textAlign: TextAlign.center,
                style: const TextStyle(
                  fontSize: 12.5,
                  fontWeight: FontWeight.w600,
                  color: AppColors.textSecondary,
                ),
              ),
              if (legend != null) ...<Widget>[
                const SizedBox(height: 12),
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(10),
                  decoration: BoxDecoration(
                    color: AppColors.primarySoft,
                    borderRadius: BorderRadius.circular(8),
                    border: Border.all(color: AppColors.primaryBorder),
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: <Widget>[
                      const Text(
                        'LEYENDA DEL PRODUCTO',
                        style: TextStyle(
                          fontSize: 10,
                          fontWeight: FontWeight.w700,
                          letterSpacing: 0.6,
                          color: AppColors.primary,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        legend,
                        style: const TextStyle(
                          fontSize: 12.5,
                          color: AppColors.primaryDark,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ],
          ),
          actions: <Widget>[
            ElevatedButton(
              key: const Key('receipt_email_modal_accept'),
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Aceptar'),
            ),
          ],
        );
      },
    );
  }

  TransactionResult get result => widget.result;
  VoidCallback get onBackToCatalog => widget.onBackToCatalog;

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
                        const SizedBox(height: 10),
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 12,
                            vertical: 10,
                          ),
                          decoration: BoxDecoration(
                            color: AppColors.primarySoft,
                            borderRadius: BorderRadius.circular(8),
                            border: Border.all(color: AppColors.primaryBorder),
                          ),
                          child: Row(
                            children: <Widget>[
                              const Icon(
                                Icons.mark_email_read_outlined,
                                size: 18,
                                color: AppColors.primary,
                              ),
                              const SizedBox(width: 8),
                              Expanded(
                                child: Text(
                                  result.isSuccess
                                      ? 'Se envió el comprobante de pago a tu correo electrónico.'
                                      : 'Se envió el comprobante de pago (En proceso) a tu correo electrónico.',
                                  style: const TextStyle(
                                    fontSize: 12.5,
                                    fontWeight: FontWeight.w700,
                                    color: AppColors.primary,
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(height: 12),
                        _buildDetailTile(
                          label: 'IDDocumento (Idempotencia)',
                          value: result.idDocumento,
                        ),
                        _buildDetailTile(
                          label: 'Cuenta de cargo',
                          value: 'Cuenta: ${result.numeroCuenta}',
                        ),
                        _buildDetailTile(
                          label: 'Teléfono',
                          value: 'Teléfono: ${result.referencia}',
                        ),
                        if (result.numAutorizacion != null)
                          _buildDetailTile(
                            label: 'Folio / Autorización',
                            value: 'Autorización: ${result.numAutorizacion}',
                            highlight: true,
                          ),
                        if (_effectiveLegend != null)
                          _buildDetailTile(
                            label: 'Leyenda del producto',
                            value: _effectiveLegend!,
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
