import 'package:equatable/equatable.dart';
import '../../domain/entities/auth_status.dart';
import '../../domain/entities/user_session.dart';

class AuthState extends Equatable {
  const AuthState({
    this.status = AuthStatusKind.unauthenticated,
    this.loading = false,
    this.session,
    this.preAuthToken,
    this.pendingCorreo,
    this.pendingPassword,
    this.conflictPlataforma,
    this.conflictFecha,
    this.conflictMessage,
    this.errorMessage,
    this.infoMessage,
  });

  final AuthStatusKind status;
  final bool loading;
  final UserSession? session;
  final String? preAuthToken;
  final String? pendingCorreo;
  final String? pendingPassword;
  final String? conflictPlataforma;
  final String? conflictFecha;
  final String? conflictMessage;
  final String? errorMessage;
  final String? infoMessage;

  AuthState copyWith({
    AuthStatusKind? status,
    bool? loading,
    UserSession? session,
    String? preAuthToken,
    String? pendingCorreo,
    String? pendingPassword,
    String? conflictPlataforma,
    String? conflictFecha,
    String? conflictMessage,
    String? errorMessage,
    String? infoMessage,
    bool clearError = false,
    bool clearInfo = false,
    bool clearSession = false,
    bool clearConflict = false,
  }) {
    return AuthState(
      status: status ?? this.status,
      loading: loading ?? this.loading,
      session: clearSession ? null : (session ?? this.session),
      preAuthToken: preAuthToken ?? this.preAuthToken,
      pendingCorreo: pendingCorreo ?? this.pendingCorreo,
      pendingPassword: pendingPassword ?? this.pendingPassword,
      conflictPlataforma:
          clearConflict ? null : (conflictPlataforma ?? this.conflictPlataforma),
      conflictFecha: clearConflict ? null : (conflictFecha ?? this.conflictFecha),
      conflictMessage:
          clearConflict ? null : (conflictMessage ?? this.conflictMessage),
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
      infoMessage: clearInfo ? null : (infoMessage ?? this.infoMessage),
    );
  }

  @override
  List<Object?> get props => <Object?>[
        status,
        loading,
        session,
        preAuthToken,
        pendingCorreo,
        pendingPassword,
        conflictPlataforma,
        conflictFecha,
        conflictMessage,
        errorMessage,
        infoMessage,
      ];
}
