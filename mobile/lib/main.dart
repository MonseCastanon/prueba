import 'package:flutter/material.dart';
import 'app.dart';
import 'core/di/injection_container.dart';
import 'features/auth/presentation/bloc/auth_bloc.dart';
import 'features/auth/presentation/bloc/auth_event.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await initDependencies();
  sl<AuthBloc>().add(const AuthCheckRequestedEvent());
  runApp(const EcommerceApp());
}
