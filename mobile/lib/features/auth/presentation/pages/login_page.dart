import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/validators/form_validators.dart';
import '../../domain/entities/auth_status.dart';
import '../bloc/auth_bloc.dart';
import '../bloc/auth_event.dart';
import '../bloc/auth_state.dart';
import '../widgets/session_conflict_dialog.dart';
import 'register_page.dart';

class LoginPage extends StatefulWidget {
  const LoginPage({super.key});

  @override
  State<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends State<LoginPage> {
  final GlobalKey<FormState> _formKey = GlobalKey<FormState>();
  final TextEditingController _emailController = TextEditingController();
  final TextEditingController _passwordController = TextEditingController();

  @override
  void dispose() {
    _emailController.dispose();
    _passwordController.dispose();
    super.dispose();
  }

  void _submitLogin() {
    if (_formKey.currentState?.validate() ?? false) {
      context.read<AuthBloc>().add(
            AuthLoginRequestedEvent(
              correo: _emailController.text.trim(),
              password: _passwordController.text,
            ),
          );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('GestoPago Comercio Digital')),
      body: BlocConsumer<AuthBloc, AuthState>(
        listener: (BuildContext context, AuthState state) {
          if (state.status == AuthStatusKind.conflictDetected) {
            showDialog<void>(
              context: context,
              barrierDismissible: false,
              builder: (BuildContext dialogContext) {
                return SessionConflictDialog(
                  plataforma: state.conflictPlataforma ?? 'WEB',
                  fecha: state.conflictFecha ?? '',
                  message: state.conflictMessage ??
                      'Ya existe una sesión activa en otro dispositivo.',
                  onConfirmForceClose: () {
                    Navigator.of(dialogContext).pop();
                    context
                        .read<AuthBloc>()
                        .add(const AuthForceCloseSessionEvent());
                  },
                  onCancel: () {
                    Navigator.of(dialogContext).pop();
                    context
                        .read<AuthBloc>()
                        .add(const AuthCancelConflictEvent());
                  },
                );
              },
            );
          }
        },
        builder: (BuildContext context, AuthState state) {
          return Center(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(24),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 440),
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
                                  Icons.lock_outline,
                                  color: AppColors.primary,
                                  size: 22,
                                ),
                              ),
                              const SizedBox(width: 12),
                              const Expanded(
                                child: Text(
                                  'Inicie sesión con su cuenta',
                                  style: TextStyle(
                                    fontSize: 20,
                                    fontWeight: FontWeight.w800,
                                    color: AppColors.textPrimary,
                                  ),
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 8),
                          const Text(
                            'Ingrese sus credenciales y complete la verificación de segundo factor (2FA).',
                            style: TextStyle(
                              fontSize: 13.5,
                              color: AppColors.textSecondary,
                            ),
                          ),
                          const SizedBox(height: 20),
                          if (state.errorMessage != null)
                            Container(
                              padding: const EdgeInsets.all(12),
                              margin: const EdgeInsets.only(bottom: 16),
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
                          TextFormField(
                            key: const Key('login_email_field'),
                            controller: _emailController,
                            keyboardType: TextInputType.emailAddress,
                            decoration: const InputDecoration(
                              labelText: 'Correo electrónico',
                              prefixIcon: Icon(
                                Icons.mail_outline,
                                color: AppColors.textSecondary,
                              ),
                            ),
                            validator: FormValidators.validateEmail,
                            enabled: !state.loading,
                          ),
                          const SizedBox(height: 16),
                          TextFormField(
                            key: const Key('login_password_field'),
                            controller: _passwordController,
                            obscureText: true,
                            decoration: const InputDecoration(
                              labelText: 'Contraseña',
                              prefixIcon: Icon(
                                Icons.key_outlined,
                                color: AppColors.textSecondary,
                              ),
                            ),
                            validator: FormValidators.validatePassword,
                            enabled: !state.loading,
                          ),
                          const SizedBox(height: 24),
                          ElevatedButton(
                            key: const Key('login_submit_button'),
                            onPressed: state.loading ? null : _submitLogin,
                            child: Text(
                              state.loading ? 'Validando...' : 'Iniciar Sesión',
                            ),
                          ),
                          const SizedBox(height: 16),
                          const Divider(color: AppColors.borderSubtle),
                          const SizedBox(height: 8),
                          TextButton(
                            key: const Key('login_go_to_register_button'),
                            onPressed: state.loading
                                ? null
                                : () {
                                    context.read<AuthBloc>().add(
                                          const AuthClearRegistrationResultEvent(),
                                        );
                                    Navigator.of(context).push(
                                      MaterialPageRoute<void>(
                                        builder: (_) => const RegisterPage(),
                                      ),
                                    );
                                  },
                            child: const Text(
                              '¿Aún no tiene cuenta? Regístrese aquí',
                              style: TextStyle(
                                color: AppColors.primary,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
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
