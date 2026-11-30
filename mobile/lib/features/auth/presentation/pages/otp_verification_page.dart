import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/validators/form_validators.dart';
import '../bloc/auth_bloc.dart';
import '../bloc/auth_event.dart';
import '../bloc/auth_state.dart';

class OtpVerificationPage extends StatefulWidget {
  const OtpVerificationPage({
    super.key,
    this.initialSeconds = 180,
    this.resendCooldownSeconds = 60,
  });

  final int initialSeconds;
  final int resendCooldownSeconds;

  @override
  State<OtpVerificationPage> createState() => _OtpVerificationPageState();
}

class _OtpVerificationPageState extends State<OtpVerificationPage> {
  final GlobalKey<FormState> _formKey = GlobalKey<FormState>();
  final TextEditingController _otpController = TextEditingController();

  late int _secondsLeft;
  late int _resendCooldown;
  Timer? _countdownTimer;

  @override
  void initState() {
    super.initState();
    _secondsLeft = widget.initialSeconds;
    _resendCooldown = widget.resendCooldownSeconds;
    _startTimers();
  }

  void _startTimers() {
    _countdownTimer?.cancel();
    _countdownTimer = Timer.periodic(const Duration(seconds: 1), (Timer timer) {
      if (!mounted) {
        timer.cancel();
        return;
      }
      final bool hasTime = _secondsLeft > 0;
      final bool hasCooldown = _resendCooldown > 0;
      if (!hasTime && !hasCooldown) {
        timer.cancel();
        return;
      }
      setState(() {
        if (_secondsLeft > 0) {
          _secondsLeft -= 1;
        }
        if (_resendCooldown > 0) {
          _resendCooldown -= 1;
        }
      });
    });
  }

  @override
  void dispose() {
    _countdownTimer?.cancel();
    _otpController.dispose();
    super.dispose();
  }

  String _formatCountdown(int totalSeconds) {
    final int mins = totalSeconds ~/ 60;
    final int secs = totalSeconds % 60;
    final String mm = mins.toString().padLeft(2, '0');
    final String ss = secs.toString().padLeft(2, '0');
    return '$mm:$ss';
  }

  void _submitOtp() {
    if (_formKey.currentState?.validate() ?? false) {
      context.read<AuthBloc>().add(
            AuthOtpSubmittedEvent(codigo: _otpController.text.trim()),
          );
    }
  }

  void _handleResendOtp() {
    context.read<AuthBloc>().add(const AuthOtpResendRequestedEvent());
    setState(() {
      _secondsLeft = widget.initialSeconds;
      _resendCooldown = widget.resendCooldownSeconds;
    });
    _startTimers();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Verificación 2FA')),
      body: BlocBuilder<AuthBloc, AuthState>(
        builder: (BuildContext context, AuthState state) {
          final bool isExpired = _secondsLeft <= 0;
          final bool canResend = !state.loading && _resendCooldown <= 0;

          return Center(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(24),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 460),
                child: Card(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: Form(
                      key: _formKey,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: <Widget>[
                          Row(
                            children: <Widget>[
                              Container(
                                width: 42,
                                height: 42,
                                decoration: BoxDecoration(
                                  color: AppColors.primarySoft,
                                  borderRadius: BorderRadius.circular(10),
                                  border: Border.all(
                                    color: AppColors.primaryBorder,
                                  ),
                                ),
                                child: const Icon(
                                  Icons.verified_user_outlined,
                                  color: AppColors.primary,
                                  size: 22,
                                ),
                              ),
                              const SizedBox(width: 12),
                              const Expanded(
                                child: Text(
                                  'Verificación en dos pasos (2FA)',
                                  style: TextStyle(
                                    fontSize: 18,
                                    fontWeight: FontWeight.w800,
                                    color: AppColors.textPrimary,
                                  ),
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 10),
                          const Text(
                            'Ingrese el código de 6 dígitos enviado a su correo electrónico',
                            style: TextStyle(
                              fontSize: 14,
                              color: AppColors.textSecondary,
                            ),
                          ),
                          const SizedBox(height: 14),
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 12,
                              vertical: 8,
                            ),
                            decoration: BoxDecoration(
                              color: AppColors.primarySoft,
                              borderRadius: BorderRadius.circular(8),
                              border: Border.all(color: AppColors.primaryBorder),
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: <Widget>[
                                const Icon(
                                  Icons.schedule_outlined,
                                  size: 16,
                                  color: AppColors.primary,
                                ),
                                const SizedBox(width: 6),
                                Text(
                                  'Tiempo restante: ${_formatCountdown(_secondsLeft)}',
                                  key: const Key('otp_countdown_text'),
                                  style: const TextStyle(
                                    fontSize: 13,
                                    fontWeight: FontWeight.w700,
                                    color: AppColors.primary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 16),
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
                          if (state.infoMessage != null)
                            Container(
                              padding: const EdgeInsets.all(12),
                              margin: const EdgeInsets.only(bottom: 12),
                              decoration: BoxDecoration(
                                color: AppColors.primarySoft,
                                borderRadius: BorderRadius.circular(8),
                                border: Border.all(
                                  color: AppColors.primaryBorder,
                                ),
                              ),
                              child: Text(
                                state.infoMessage!,
                                style: const TextStyle(
                                  color: AppColors.primary,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                            ),
                          TextFormField(
                            key: const Key('otp_code_field'),
                            controller: _otpController,
                            keyboardType: TextInputType.number,
                            inputFormatters: <TextInputFormatter>[
                              FilteringTextInputFormatter.digitsOnly,
                              LengthLimitingTextInputFormatter(6),
                            ],
                            maxLength: 6,
                            textAlign: TextAlign.center,
                            style: const TextStyle(
                              fontSize: 20,
                              fontWeight: FontWeight.w800,
                              letterSpacing: 6,
                            ),
                            decoration: const InputDecoration(
                              labelText: 'Código OTP (6 dígitos)',
                            ),
                            validator: FormValidators.validateOtp,
                            enabled: !state.loading && !isExpired,
                          ),
                          const SizedBox(height: 16),
                          ElevatedButton(
                            key: const Key('otp_verify_button'),
                            onPressed:
                                (state.loading || isExpired) ? null : _submitOtp,
                            child: Text(
                              state.loading
                                  ? 'Verificando...'
                                  : 'Verificar Código',
                            ),
                          ),
                          const SizedBox(height: 10),
                          OutlinedButton(
                            key: const Key('otp_resend_button'),
                            onPressed: canResend ? _handleResendOtp : null,
                            child: Text(
                              _resendCooldown > 0
                                  ? 'Reenviar código OTP (${_resendCooldown}s)'
                                  : 'Reenviar código OTP',
                            ),
                          ),
                          const SizedBox(height: 10),
                          OutlinedButton(
                            key: const Key('otp_cancel_button'),
                            style: OutlinedButton.styleFrom(
                              backgroundColor: AppColors.dangerSoft,
                              foregroundColor: AppColors.danger,
                              side: const BorderSide(
                                color: AppColors.dangerBorder,
                              ),
                            ),
                            onPressed: state.loading
                                ? null
                                : () => context
                                    .read<AuthBloc>()
                                    .add(const AuthLogoutRequestedEvent()),
                            child: const Text('Cancelar'),
                          ),
                        ],
                      ),
                    ),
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
