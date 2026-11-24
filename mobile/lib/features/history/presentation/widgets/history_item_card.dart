import 'package:flutter/material.dart';
import '../../../../core/constants/app_colors.dart';
import '../../domain/entities/purchase_record.dart';

class HistoryItemCard extends StatelessWidget {
  const HistoryItemCard({
    super.key,
    required this.record,
  });

  final PurchaseRecord record;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      tileColor: AppColors.surface,
      title: Text(
        record.descripcionProducto,
        style: const TextStyle(fontWeight: FontWeight.bold),
      ),
      subtitle: Text(
        'Ref: ${record.referenciaEnmascarada} • ${record.fechaEnvio}\n'
        'Folio: ${record.autorizacionProveedor ?? "—"}',
      ),
      isThreeLine: true,
      trailing: Text(
        '\$${record.monto.toStringAsFixed(2)}',
        style: const TextStyle(
          fontSize: 16,
          fontWeight: FontWeight.bold,
          color: AppColors.success,
        ),
      ),
    );
  }
}
