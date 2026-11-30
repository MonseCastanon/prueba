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
      content: Text(
        'Ya tiene una sesión activa en otro dispositivo ($plataforma). ¿Desea cerrarla para continuar aquí?',
      ),
      actions: <Widget>[
        OutlinedButton(
          onPressed: onCancel,
          child: const Text('Cancelar'),
        ),
        ElevatedButton(
          style: ElevatedButton.styleFrom(
            backgroundColor: AppColors.danger,
          ),
          onPressed: onConfirmForceClose,
          child: const Text('Cerrar sesión'),
        ),
      ],
    );
  }
}
