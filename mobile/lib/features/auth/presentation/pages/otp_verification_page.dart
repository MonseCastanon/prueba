import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/validators/form_validators.dart';
import '../bloc/auth_bloc.dart';
import '../bloc/auth_event.dart';
import '../bloc/auth_state.dart';

class OtpVerificationPage extends StatefulWidget {
  const OtpVerificationPage({super.key});

  @override
  State<OtpVerificationPage> createState() => _OtpVerificationPageState();
}

class _OtpVerificationPageState extends State<OtpVerificationPage> {
  final GlobalKey<FormState> _formKey = GlobalKey<FormState>();
  final TextEditingController _otpController = TextEditingController();

  @override
  void dispose() {
    _otpController.dispose();
    super.dispose();
  }

  void _submitOtp() {
    if (_formKey.currentState?.validate() ?? false) {
      context.read<AuthBloc>().add(
            AuthOtpSubmittedEvent(codigo: _otpController.text.trim()),
          );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Verificación 2FA')),
      body: BlocBuilder<AuthBloc, AuthState>(
        builder: (BuildContext context, AuthState state) {
          return Center(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(24),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 420),
                child: Form(
                  key: _formKey,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: <Widget>[
                      const Text(
                        'Ingrese el código de 6 dígitos enviado a su correo electrónico',
                        style: TextStyle(fontSize: 16),
                      ),
                      const SizedBox(height: 16),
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
                      if (state.infoMessage != null)
                        Container(
                          padding: const EdgeInsets.all(12),
                          margin: const EdgeInsets.only(bottom: 12),
                          color: Colors.green.shade50,
                          child: Text(
                            state.infoMessage!,
                            style: TextStyle(color: Colors.green.shade800),
                          ),
                        ),
                      TextFormField(
                        key: const Key('otp_code_field'),
                        controller: _otpController,
                        keyboardType: TextInputType.number,
                        maxLength: 6,
                        decoration: const InputDecoration(
                          labelText: 'Código OTP (6 dígitos)',
                        ),
                        validator: FormValidators.validateOtp,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 16),
                      ElevatedButton(
                        key: const Key('otp_verify_button'),
                        onPressed: state.loading ? null : _submitOtp,
                        child: Text(
                          state.loading ? 'Verificando...' : 'Verificar Código',
                        ),
                      ),
                      const SizedBox(height: 8),
                      TextButton(
                        key: const Key('otp_resend_button'),
                        onPressed: state.loading
                            ? null
                            : () => context
                                .read<AuthBloc>()
                                .add(const AuthOtpResendRequestedEvent()),
                        child: const Text('Reenviar código OTP'),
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
