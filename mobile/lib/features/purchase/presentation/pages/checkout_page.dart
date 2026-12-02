import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/di/injection_container.dart';
import '../../../../core/validators/form_validators.dart';
import '../../../auth/data/datasources/auth_remote_data_source.dart';
import '../../../auth/data/models/client_profile_model.dart';
import '../../../auth/domain/entities/client_profile.dart';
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
      TextEditingController(text: '9080123456789012');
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
    _loadAuthenticatedClientAccount();
  }

  Future<void> _loadAuthenticatedClientAccount() async {
    if (!sl.isRegistered<AuthRemoteDataSource>()) {
      return;
    }
    try {
      final ClientProfileModel? profile =
          await sl<AuthRemoteDataSource>().fetchCurrentProfile();
      final ClientAccountSummary? activeAccount = profile?.activeAccount;
      if (mounted &&
          activeAccount != null &&
          activeAccount.numeroCuenta.trim().isNotEmpty) {
        setState(() {
          _accountController.text = activeAccount.numeroCuenta.trim();
        });
        return;
      }
    } catch (_) {
      // Reintenta mediante /cuentas/consulta
    }
    try {
      final List<ClientAccountSummaryModel> accounts =
          await sl<AuthRemoteDataSource>().fetchCurrentAccounts();
      if (mounted && accounts.isNotEmpty) {
        final ClientAccountSummaryModel active = accounts.firstWhere(
          (ClientAccountSummaryModel c) =>
              c.activa || c.estatus.toUpperCase() == 'ACTIVA',
          orElse: () => accounts.first,
        );
        if (active.numeroCuenta.trim().isNotEmpty) {
          setState(() {
            _accountController.text = active.numeroCuenta.trim();
          });
        }
      }
    } catch (_) {
      // Mantiene la cuenta actual si la consulta falla o en entorno de pruebas
    }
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

  String _formatMaskedAccount(String raw) {
    final String clean = raw.trim();
    if (clean.length >= 4) {
      return '•••• ${clean.substring(clean.length - 4)}';
    }
    return clean.isEmpty ? '—' : clean;
  }

  Widget _buildBrickCard({
    required String title,
    required String subtitle,
    required List<Widget> children,
  }) {
    return Container(
      padding: const EdgeInsets.all(16),
      margin: const EdgeInsets.only(bottom: 14),
      decoration: BoxDecoration(
        color: AppColors.surfaceSubtle,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: AppColors.borderSubtle),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: <Widget>[
          Text(
            title,
            style: const TextStyle(
              fontSize: 15,
              fontWeight: FontWeight.w800,
              color: AppColors.primary,
            ),
          ),
          const SizedBox(height: 3),
          Text(
            subtitle,
            style: const TextStyle(
              fontSize: 12.5,
              color: AppColors.textSecondary,
            ),
          ),
          const Divider(height: 20, color: AppColors.borderSubtle),
          ...children,
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final double effectiveMonto = widget.product.isFixedPrice
        ? widget.product.precio
        : (double.tryParse(_amountController.text) ?? 0);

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
            padding: const EdgeInsets.all(20),
            child: Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 720),
                child: Form(
                  key: _formKey,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: <Widget>[
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: <Widget>[
                          const Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: <Widget>[
                                Text(
                                  'AUTORIZACIÓN BANCARIA',
                                  style: TextStyle(
                                    fontSize: 11,
                                    fontWeight: FontWeight.w700,
                                    letterSpacing: 1.2,
                                    color: AppColors.primary,
                                  ),
                                ),
                                SizedBox(height: 2),
                                Text(
                                  'Ingrese el número de teléfono a 10 dígitos y autorice con su PIN.',
                                  style: TextStyle(
                                    fontSize: 13,
                                    color: AppColors.textSecondary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 10,
                              vertical: 6,
                            ),
                            decoration: BoxDecoration(
                              color: AppColors.primarySoft,
                              borderRadius: BorderRadius.circular(999),
                              border: Border.all(
                                color: AppColors.primaryBorder,
                              ),
                            ),
                            child: const Row(
                              mainAxisSize: MainAxisSize.min,
                              children: <Widget>[
                                Icon(
                                  Icons.lock_outline,
                                  size: 14,
                                  color: AppColors.primary,
                                ),
                                SizedBox(width: 4),
                                Text(
                                  'Cifrado',
                                  style: TextStyle(
                                    fontSize: 11.5,
                                    fontWeight: FontWeight.w700,
                                    color: AppColors.primary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 14),
                      if (state.status == PurchaseFlowStatus.verifying)
                        Container(
                          padding: const EdgeInsets.all(12),
                          margin: const EdgeInsets.only(bottom: 12),
                          decoration: BoxDecoration(
                            color: AppColors.primarySoft,
                            borderRadius: BorderRadius.circular(8),
                            border: Border.all(color: AppColors.primaryBorder),
                          ),
                          child: const Text(
                            'Verificando resultado de la transacción...',
                            style: TextStyle(
                              fontWeight: FontWeight.w700,
                              color: AppColors.primary,
                            ),
                          ),
                        ),
                      if (state.errorMessage != null)
                        Container(
                          padding: const EdgeInsets.all(12),
                          margin: const EdgeInsets.only(bottom: 12),
                          decoration: BoxDecoration(
                            color: AppColors.dangerSoft,
                            borderRadius: BorderRadius.circular(8),
                            border: Border.all(color: AppColors.dangerBorder),
                          ),
                          child: Text(
                            state.errorMessage!,
                            style: const TextStyle(
                              color: AppColors.danger,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ),
                      Card(
                        clipBehavior: Clip.antiAlias,
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: <Widget>[
                            Container(
                              color: AppColors.navyDark,
                              padding: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: <Widget>[
                                  const Text(
                                    'DETALLE DEL CARGO',
                                    style: TextStyle(
                                      fontSize: 10.5,
                                      fontWeight: FontWeight.w700,
                                      letterSpacing: 1.4,
                                      color: AppColors.primaryBorder,
                                    ),
                                  ),
                                  const SizedBox(height: 2),
                                  Text(
                                    widget.product.producto,
                                    style: const TextStyle(
                                      fontSize: 18,
                                      fontWeight: FontWeight.w800,
                                      color: Colors.white,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            Padding(
                              padding: const EdgeInsets.all(16),
                              child: Column(
                                children: <Widget>[
                                  Row(
                                    mainAxisAlignment:
                                        MainAxisAlignment.spaceBetween,
                                    children: <Widget>[
                                      const Text(
                                        'Servicio:',
                                        style: TextStyle(
                                          color: AppColors.textSecondary,
                                        ),
                                      ),
                                      Text(
                                        widget.product.servicio,
                                        style: const TextStyle(
                                          fontWeight: FontWeight.w700,
                                        ),
                                      ),
                                    ],
                                  ),
                                  const SizedBox(height: 6),
                                  Row(
                                    mainAxisAlignment:
                                        MainAxisAlignment.spaceBetween,
                                    children: <Widget>[
                                      const Text(
                                        'Cuenta de cargo:',
                                        style: TextStyle(
                                          color: AppColors.textSecondary,
                                        ),
                                      ),
                                      Text(
                                        _formatMaskedAccount(
                                          _accountController.text,
                                        ),
                                        style: const TextStyle(
                                          fontWeight: FontWeight.w700,
                                        ),
                                      ),
                                    ],
                                  ),
                                  const SizedBox(height: 6),
                                  Row(
                                    mainAxisAlignment:
                                        MainAxisAlignment.spaceBetween,
                                    children: <Widget>[
                                      const Text(
                                        'Total a pagar:',
                                        style: TextStyle(
                                          fontWeight: FontWeight.w700,
                                        ),
                                      ),
                                      Text(
                                        '\$${effectiveMonto.toStringAsFixed(2)} MXN',
                                        style: const TextStyle(
                                          fontSize: 17,
                                          fontWeight: FontWeight.w800,
                                          color: AppColors.primary,
                                        ),
                                      ),
                                    ],
                                  ),
                                  if (widget.product.legend != null &&
                                      widget.product.legend!
                                          .trim()
                                          .isNotEmpty) ...<Widget>[
                                    const SizedBox(height: 12),
                                    Container(
                                      width: double.infinity,
                                      padding: const EdgeInsets.all(12),
                                      decoration: BoxDecoration(
                                        color: AppColors.primarySoft,
                                        borderRadius: BorderRadius.circular(8),
                                        border: Border.all(
                                          color: AppColors.primaryBorder,
                                        ),
                                      ),
                                      child: Column(
                                        crossAxisAlignment:
                                            CrossAxisAlignment.start,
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
                                            widget.product.legend!.trim(),
                                            style: const TextStyle(
                                              fontSize: 13,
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
                          ],
                        ),
                      ),
                      const SizedBox(height: 14),
                      Card(
                        child: Padding(
                          padding: const EdgeInsets.all(18),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: <Widget>[
                              _buildBrickCard(
                                title: 'Medio de Pago',
                                subtitle:
                                    'Cuenta bancaria de donde se realizará el cargo directo.',
                                children: <Widget>[
                                  TextFormField(
                                    key: const Key('checkout_account_field'),
                                    controller: _accountController,
                                    keyboardType: TextInputType.number,
                                    inputFormatters: <TextInputFormatter>[
                                      FilteringTextInputFormatter.digitsOnly,
                                    ],
                                    enabled: !state.isBusy,
                                    onChanged: (_) => setState(() {}),
                                    decoration: const InputDecoration(
                                      labelText: 'Número de cuenta',
                                    ),
                                    validator: FormValidators.validateAccount,
                                  ),
                                ],
                              ),
                              _buildBrickCard(
                                title: 'Datos del Servicio a Pagar',
                                subtitle:
                                    'Número de teléfono destino para aplicar el servicio.',
                                children: <Widget>[
                                  TextFormField(
                                    key: const Key('checkout_reference_field'),
                                    controller: _referenceController,
                                    keyboardType: TextInputType.phone,
                                    inputFormatters: <TextInputFormatter>[
                                      FilteringTextInputFormatter.digitsOnly,
                                      LengthLimitingTextInputFormatter(10),
                                    ],
                                    enabled: !state.isBusy,
                                    decoration: const InputDecoration(
                                      labelText: 'Número de teléfono (10 dígitos)',
                                      hintText: '5512345678',
                                    ),
                                    validator: FormValidators.validatePhone10,
                                  ),
                                  if (!widget.product.isFixedPrice) ...<Widget>[
                                    const SizedBox(height: 12),
                                    TextFormField(
                                      key: const Key('checkout_amount_field'),
                                      controller: _amountController,
                                      keyboardType:
                                          const TextInputType.numberWithOptions(
                                        decimal: true,
                                      ),
                                      inputFormatters: <TextInputFormatter>[
                                        FilteringTextInputFormatter.allow(
                                          RegExp(r'[0-9.]'),
                                        ),
                                      ],
                                      enabled: !state.isBusy,
                                      onChanged: (_) => setState(() {}),
                                      decoration: const InputDecoration(
                                        labelText: 'Monto a pagar (MXN)',
                                      ),
                                    ),
                                  ],
                                ],
                              ),
                              _buildBrickCard(
                                title: 'Firma Transaccional',
                                subtitle:
                                    'Ingrese su PIN de seguridad de 4 a 6 dígitos para autorizar.',
                                children: <Widget>[
                                  PinInputWidget(
                                    controller: _pinController,
                                    enabled: !state.isBusy,
                                  ),
                                ],
                              ),
                              const SizedBox(height: 6),
                              AntiDoubleClickButton(
                                key: const Key('checkout_submit_button'),
                                label: 'Confirmar y Pagar',
                                busyLabel:
                                    state.status == PurchaseFlowStatus.verifying
                                        ? 'Verificando resultado...'
                                        : 'Procesando...',
                                isBusy: state.isBusy,
                                onPressed: _submitPurchase,
                              ),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          );
        },
      ),
    );
  }
}
