import 'package:flutter/material.dart';

class AntiDoubleClickButton extends StatefulWidget {
  const AntiDoubleClickButton({
    super.key,
    required this.label,
    required this.onPressed,
    this.isBusy = false,
    this.busyLabel = 'Procesando...',
  });

  final String label;
  final String busyLabel;
  final bool isBusy;
  final Future<void> Function() onPressed;

  @override
  State<AntiDoubleClickButton> createState() => _AntiDoubleClickButtonState();
}

class _AntiDoubleClickButtonState extends State<AntiDoubleClickButton> {
  bool _localLocked = false;

  Future<void> _handleTap() async {
    if (_localLocked || widget.isBusy) {
      return;
    }
    setState(() {
      _localLocked = true;
    });
    try {
      await widget.onPressed();
    } finally {
      if (mounted) {
        setState(() {
          _localLocked = false;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final bool disabled = _localLocked || widget.isBusy;
    return ElevatedButton(
      onPressed: disabled ? null : _handleTap,
      child: Row(
        mainAxisSize: MainAxisSize.min,
        mainAxisAlignment: MainAxisAlignment.center,
        children: <Widget>[
          if (disabled) ...<Widget>[
            const SizedBox(
              width: 18,
              height: 18,
              child: CircularProgressIndicator(
                strokeWidth: 2,
                color: Colors.white,
              ),
            ),
            const SizedBox(width: 10),
          ],
          Text(disabled ? widget.busyLabel : widget.label),
        ],
      ),
    );
  }
}
