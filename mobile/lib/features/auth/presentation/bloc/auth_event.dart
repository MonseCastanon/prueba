import 'package:equatable/equatable.dart';
import '../../domain/entities/registration_data.dart';

abstract class AuthEvent extends Equatable {
  const AuthEvent();

  @override
  List<Object?> get props => const <Object?>[];
}

class AuthCheckRequestedEvent extends AuthEvent {
  const AuthCheckRequestedEvent();
}

class AuthLoginRequestedEvent extends AuthEvent {
  const AuthLoginRequestedEvent({
    required this.correo,
    required this.password,
  });

  final String correo;
  final String password;

  @override
  List<Object?> get props => <Object?>[correo, password];
}

class AuthForceCloseSessionEvent extends AuthEvent {
  const AuthForceCloseSessionEvent();
}

class AuthCancelConflictEvent extends AuthEvent {
  const AuthCancelConflictEvent();
}

class AuthOtpSubmittedEvent extends AuthEvent {
  const AuthOtpSubmittedEvent({required this.codigo});

  final String codigo;

  @override
  List<Object?> get props => <Object?>[codigo];
}

class AuthOtpResendRequestedEvent extends AuthEvent {
  const AuthOtpResendRequestedEvent();
}

class AuthLogoutRequestedEvent extends AuthEvent {
  const AuthLogoutRequestedEvent();
}

class AuthSessionExpiredEvent extends AuthEvent {
  const AuthSessionExpiredEvent({required this.reason});

  final String reason;

  @override
  List<Object?> get props => <Object?>[reason];
}

class AuthRegisterClientRequestedEvent extends AuthEvent {
  const AuthRegisterClientRequestedEvent({required this.input});

  final RegistrationInput input;

  @override
  List<Object?> get props => <Object?>[input];
}

class AuthClearRegistrationResultEvent extends AuthEvent {
  const AuthClearRegistrationResultEvent();
}
