import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../../../../core/validators/form_validators.dart';

class PinInputWidget extends StatelessWidget {
  const PinInputWidget({
    super.key,
    required this.controller,
    this.enabled = true,
  });

  final TextEditingController controller;
  final bool enabled;

  @override
  Widget build(BuildContext context) {
    return TextFormField(
      key: const Key('checkout_pin_field'),
      controller: controller,
      obscureText: true,
      keyboardType: TextInputType.number,
      inputFormatters: <TextInputFormatter>[
        FilteringTextInputFormatter.digitsOnly,
        LengthLimitingTextInputFormatter(6),
      ],
      maxLength: 6,
      enabled: enabled,
      decoration: const InputDecoration(
        labelText: 'PIN Transaccional (4 a 6 dígitos)',
      ),
      validator: FormValidators.validatePin,
    );
  }
}
