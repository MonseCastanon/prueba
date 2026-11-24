import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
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
      appBar: AppBar(title: const Text('Comercio Digital — Acceso')),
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
                constraints: const BoxConstraints(maxWidth: 420),
                child: Form(
                  key: _formKey,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: <Widget>[
                      const Text(
                        'Inicie sesión con su cuenta',
                        style: TextStyle(
                          fontSize: 22,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                      const SizedBox(height: 16),
                      if (state.errorMessage != null)
                        Container(
                          padding: const EdgeInsets.all(12),
                          margin: const EdgeInsets.only(bottom: 16),
                          color: Colors.red.shade50,
                          child: Text(
                            state.errorMessage!,
                            style: TextStyle(color: Colors.red.shade800),
                          ),
                        ),
                      TextFormField(
                        key: const Key('login_email_field'),
                        controller: _emailController,
                        keyboardType: TextInputType.emailAddress,
                        decoration: const InputDecoration(
                          labelText: 'Correo electrónico',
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
                      const SizedBox(height: 12),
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
                        child: const Text('¿Aún no tiene cuenta? Regístrese aquí'),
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
