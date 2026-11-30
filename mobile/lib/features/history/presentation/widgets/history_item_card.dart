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

  @override
  Widget build(BuildContext context) {
    final (String statusLabel, Color statusColor, Color statusBg) =
        _resolveStatusStyle(record.estado);

    return Card(
      margin: const EdgeInsets.symmetric(vertical: 4),
      child: ListTile(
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
        subtitle: Text(
          'Ref: ${record.referenciaEnmascarada} • ${record.fechaEnvio}\n'
          'Folio: ${record.autorizacionProveedor ?? "—"}',
          style: const TextStyle(
            fontSize: 12.5,
            color: AppColors.textSecondary,
          ),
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
