import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/validators/form_validators.dart';
import '../../../catalog/domain/entities/product.dart';
import '../../domain/entities/transaction_result.dart';
import '../bloc/purchase_bloc.dart';
import '../bloc/purchase_event.dart';
import '../bloc/purchase_state.dart';
import '../widgets/anti_double_click_button.dart';
import '../widgets/pin_input_widget.dart';

class CheckoutPage extends StatefulWidget {
  const CheckoutPage({
    super.key,
    required this.product,
    required this.onTransactionFinished,
  });

  final Product product;
  final ValueChanged<TransactionResult> onTransactionFinished;

  @override
  State<CheckoutPage> createState() => _CheckoutPageState();
}

class _CheckoutPageState extends State<CheckoutPage> {
  final GlobalKey<FormState> _formKey = GlobalKey<FormState>();
  final TextEditingController _accountController =
      TextEditingController(text: '9080512384');
  final TextEditingController _referenceController = TextEditingController();
  late final TextEditingController _amountController;
  final TextEditingController _pinController = TextEditingController();

  @override
  void initState() {
    super.initState();
    _amountController = TextEditingController(
      text: widget.product.isFixedPrice
          ? widget.product.precio.toStringAsFixed(2)
          : '100.00',
    );
  }

  @override
  void dispose() {
    _accountController.dispose();
    _referenceController.dispose();
    _amountController.dispose();
    _pinController.dispose();
    super.dispose();
  }

  Future<void> _submitPurchase() async {
    if (!(_formKey.currentState?.validate() ?? false)) {
      return;
    }
    final double monto = widget.product.isFixedPrice
        ? widget.product.precio
        : (double.tryParse(_amountController.text) ?? 0);

    context.read<PurchaseBloc>().add(
          PurchaseSubmittedEvent(
            numeroCuenta: _accountController.text.trim(),
            idServicio: widget.product.idServicio,
            idProducto: widget.product.idProducto,
            referencia: _referenceController.text.trim(),
            monto: monto,
            pin: _pinController.text.trim(),
          ),
        );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Confirmar Compra')),
      body: BlocConsumer<PurchaseBloc, PurchaseState>(
        listener: (BuildContext context, PurchaseState state) {
          if (state.status == PurchaseFlowStatus.completed &&
              state.result != null) {
            widget.onTransactionFinished(state.result!);
          }
        },
        builder: (BuildContext context, PurchaseState state) {
          return SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: Form(
              key: _formKey,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: <Widget>[
                  Text(
                    widget.product.producto,
                    style: const TextStyle(
                      fontSize: 20,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  const SizedBox(height: 16),
                  if (state.status == PurchaseFlowStatus.verifying)
                    const Padding(
                      padding: EdgeInsets.only(bottom: 12),
                      child: Text(
                        'Verificando resultado de la transacción...',
                        style: TextStyle(fontWeight: FontWeight.w600),
                      ),
                    ),
                  if (state.errorMessage != null)
                    Container(
                      padding: const EdgeInsets.all(12),
                      margin: const EdgeInsets.only(bottom: 12),
                      color: Colors.red.shade50,
                      child: Text(
                        state.errorMessage!,
                        style: TextStyle(color: Colors.red.shade800),
                      ),
                    ),
                  TextFormField(
                    key: const Key('checkout_account_field'),
                    controller: _accountController,
                    keyboardType: TextInputType.number,
                    enabled: !state.isBusy,
                    decoration: const InputDecoration(
                      labelText: 'Número de cuenta',
                    ),
                    validator: FormValidators.validateAccount,
                  ),
                  const SizedBox(height: 12),
                  TextFormField(
                    key: const Key('checkout_reference_field'),
                    controller: _referenceController,
                    enabled: !state.isBusy,
                    decoration: const InputDecoration(
                      labelText: 'Referencia o teléfono',
                    ),
                    validator: FormValidators.validateReference,
                  ),
                  const SizedBox(height: 12),
                  if (!widget.product.isFixedPrice)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: TextFormField(
                        key: const Key('checkout_amount_field'),
                        controller: _amountController,
                        keyboardType: TextInputType.number,
                        enabled: !state.isBusy,
                        decoration: const InputDecoration(
                          labelText: 'Monto a pagar (MXN)',
                        ),
                      ),
                    ),
                  PinInputWidget(
                    controller: _pinController,
                    enabled: !state.isBusy,
                  ),
                  const SizedBox(height: 20),
                  AntiDoubleClickButton(
                    key: const Key('checkout_submit_button'),
                    label: 'Confirmar y Pagar',
                    busyLabel: state.status == PurchaseFlowStatus.verifying
                        ? 'Verificando resultado...'
                        : 'Procesando...',
                    isBusy: state.isBusy,
                    onPressed: _submitPurchase,
                  ),
                ],
              ),
            ),
          );
        },
      ),
    );
  }
}
