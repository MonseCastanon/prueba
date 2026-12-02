import 'package:flutter/material.dart';
import '../../../../core/constants/app_colors.dart';
import '../../domain/entities/purchase_record.dart';

class HistoryItemCard extends StatelessWidget {
  const HistoryItemCard({
    super.key,
    required this.record,
  });

  final PurchaseRecord record;

  (String, Color, Color) _resolveStatusStyle(String estado) {
    final String upper = estado.trim().toUpperCase();
    if (upper == 'EXITOSA') {
      return ('PAGADO', AppColors.primary, AppColors.primarySoft);
    }
    if (upper == 'PENDIENTE' ||
        upper == 'ENVIADA' ||
        upper == 'INCIERTA' ||
        upper == 'REVISION_MANUAL') {
      final String label =
          upper == 'INCIERTA' ? 'INCIERTA (SIN CARGO)' : 'PENDIENTE';
      return (label, AppColors.warning, AppColors.surfaceSubtle);
    }
    return ('NO REALIZADA (SIN CARGO)', AppColors.danger, AppColors.dangerSoft);
  }

  void _showDetailDialog(BuildContext context) {
    final String legendText = (record.legend ?? '').trim();
    showDialog<void>(
      context: context,
      builder: (BuildContext dialogContext) {
        return AlertDialog(
          title: const Text('Detalle del Comprobante'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: <Widget>[
                Text(
                  record.descripcionProducto,
                  style: const TextStyle(
                    fontSize: 16,
                    fontWeight: FontWeight.w800,
                    color: AppColors.textPrimary,
                  ),
                ),
                const SizedBox(height: 10),
                Text('ID Transacción: ${record.idTransaccion}'),
                const SizedBox(height: 4),
                Text('Referencia: ${record.referenciaEnmascarada}'),
                const SizedBox(height: 4),
                Text('Importe: \$${record.monto.toStringAsFixed(2)} MXN'),
                const SizedBox(height: 4),
                Text('Estatus: ${record.estado}'),
                const SizedBox(height: 4),
                Text('Folio / Autorización: ${record.autorizacionProveedor ?? "—"}'),
                const SizedBox(height: 4),
                Text('Fecha: ${record.fechaEnvio}'),
                if (legendText.isNotEmpty) ...<Widget>[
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
                            fontSize: 10.5,
                            fontWeight: FontWeight.w700,
                            letterSpacing: 0.6,
                            color: AppColors.primary,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          legendText,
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
          ),
          actions: <Widget>[
            ElevatedButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Cerrar'),
            ),
          ],
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final (String statusLabel, Color statusColor, Color statusBg) =
        _resolveStatusStyle(record.estado);
    final String legendText = (record.legend ?? '').trim();

    return Card(
      margin: const EdgeInsets.symmetric(vertical: 4),
      child: ListTile(
        onTap: () => _showDetailDialog(context),
        contentPadding: const EdgeInsets.symmetric(
          horizontal: 16,
          vertical: 8,
        ),
        leading: Container(
          width: 42,
          height: 42,
          decoration: BoxDecoration(
            color: AppColors.primarySoft,
            borderRadius: BorderRadius.circular(10),
            border: Border.all(color: AppColors.primaryBorder),
          ),
          child: const Icon(
            Icons.receipt_long_outlined,
            color: AppColors.primary,
            size: 22,
          ),
        ),
        title: Text(
          record.descripcionProducto,
          style: const TextStyle(
            fontWeight: FontWeight.w800,
            color: AppColors.textPrimary,
          ),
        ),
        subtitle: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Text(
              'Ref: ${record.referenciaEnmascarada} • ${record.fechaEnvio}\n'
              'Folio: ${record.autorizacionProveedor ?? "—"}',
              style: const TextStyle(
                fontSize: 12.5,
                color: AppColors.textSecondary,
              ),
            ),
            if (legendText.isNotEmpty) ...<Widget>[
              const SizedBox(height: 4),
              Text(
                legendText,
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: const TextStyle(
                  fontSize: 12,
                  color: AppColors.primaryDark,
                ),
              ),
            ],
          ],
        ),
        isThreeLine: true,
        trailing: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.end,
          children: <Widget>[
            Text(
              '\$${record.monto.toStringAsFixed(2)}',
              style: const TextStyle(
                fontSize: 15,
                fontWeight: FontWeight.w800,
                color: AppColors.primary,
              ),
            ),
            const SizedBox(height: 4),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
              decoration: BoxDecoration(
                color: statusBg,
                borderRadius: BorderRadius.circular(6),
              ),
              child: Text(
                statusLabel,
                style: TextStyle(
                  fontSize: 9.5,
                  fontWeight: FontWeight.w700,
                  color: statusColor,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
