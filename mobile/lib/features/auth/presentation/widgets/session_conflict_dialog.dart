import 'package:flutter/material.dart';
import '../../../../core/constants/app_colors.dart';

class SessionConflictDialog extends StatelessWidget {
  const SessionConflictDialog({
    super.key,
    required this.plataforma,
    required this.fecha,
    required this.message,
    required this.onConfirmForceClose,
    required this.onCancel,
  });

  final String plataforma;
  final String fecha;
  final String message;
  final VoidCallback onConfirmForceClose;
  final VoidCallback onCancel;

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: const Text('Sesión activa detectada'),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: <Widget>[
          Text(message),
          const SizedBox(height: 12),
          Text('Plataforma activa: $plataforma'),
          if (fecha.isNotEmpty) Text('Fecha de inicio: $fecha'),
        ],
      ),
      actions: <Widget>[
        TextButton(
          onPressed: onCancel,
          child: const Text('Cancelar'),
        ),
        ElevatedButton(
          style: ElevatedButton.styleFrom(
            backgroundColor: AppColors.danger,
          ),
          onPressed: onConfirmForceClose,
          child: const Text(
            'Cerrar sesión en otro dispositivo y continuar',
          ),
        ),
      ],
    );
  }
}
