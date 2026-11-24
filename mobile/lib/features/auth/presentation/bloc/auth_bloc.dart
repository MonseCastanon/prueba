import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/error/exceptions.dart';
import '../../domain/entities/auth_status.dart';
import '../../domain/entities/registration_data.dart';
import '../../domain/entities/user_session.dart';
import '../../domain/usecases/login_usecase.dart';
import '../../domain/usecases/logout_usecase.dart';
import '../../domain/usecases/register_client_usecase.dart';
import '../../domain/usecases/terminate_other_sessions_usecase.dart';
import '../../domain/usecases/verify_otp_usecase.dart';
import 'auth_event.dart';
import 'auth_state.dart';

class AuthBloc extends Bloc<AuthEvent, AuthState> {
  AuthBloc({
    required LoginUseCase loginUseCase,
    required VerifyOtpUseCase verifyOtpUseCase,
    required TerminateOtherSessionsUseCase terminateOtherSessionsUseCase,
    required LogoutUseCase logoutUseCase,
    RegisterClientUseCase? registerClientUseCase,
  })  : _login = loginUseCase,
        _verifyOtp = verifyOtpUseCase,
        _terminateSessions = terminateOtherSessionsUseCase,
        _logout = logoutUseCase,
        _registerClient = registerClientUseCase,
        super(const AuthState()) {
    on<AuthCheckRequestedEvent>(_onCheckRequested);
    on<AuthLoginRequestedEvent>(_onLoginRequested);
    on<AuthForceCloseSessionEvent>(_onForceCloseSession);
    on<AuthCancelConflictEvent>(_onCancelConflict);
    on<AuthOtpSubmittedEvent>(_onOtpSubmitted);
    on<AuthOtpResendRequestedEvent>(_onOtpResendRequested);
    on<AuthLogoutRequestedEvent>(_onLogoutRequested);
    on<AuthSessionExpiredEvent>(_onSessionExpired);
    on<AuthRegisterClientRequestedEvent>(_onRegisterClientRequested);
    on<AuthClearRegistrationResultEvent>(_onClearRegistrationResult);
  }

  final LoginUseCase _login;
  final VerifyOtpUseCase _verifyOtp;
  final TerminateOtherSessionsUseCase _terminateSessions;
  final LogoutUseCase _logout;
  final RegisterClientUseCase? _registerClient;

  Future<void> _onCheckRequested(
    AuthCheckRequestedEvent event,
    Emitter<AuthState> emit,
  ) async {
    emit(state.copyWith(loading: true, clearError: true));
    final UserSession? restored = await _logout.restoreSession();
    if (restored != null) {
      emit(
        state.copyWith(
          status: AuthStatusKind.authenticated,
          session: restored,
          loading: false,
        ),
      );
    } else {
      emit(
        state.copyWith(
          status: AuthStatusKind.unauthenticated,
          loading: false,
          clearSession: true,
        ),
      );
    }
  }

  Future<void> _onLoginRequested(
    AuthLoginRequestedEvent event,
    Emitter<AuthState> emit,
  ) async {
    emit(
      state.copyWith(
        loading: true,
        clearError: true,
        clearInfo: true,
        clearConflict: true,
      ),
    );
    try {
      final PreAuthResult result = await _login(
        correo: event.correo,
        password: event.password,
      );
      emit(
        state.copyWith(
          status: AuthStatusKind.otpRequired,
          loading: false,
          preAuthToken: result.preAuthToken,
          infoMessage: result.mensaje,
          pendingCorreo: event.correo,
          pendingPassword: event.password,
        ),
      );
    } on SessionConflictException catch (conflict) {
      emit(
        state.copyWith(
          status: AuthStatusKind.conflictDetected,
          loading: false,
          pendingCorreo: event.correo,
          pendingPassword: event.password,
          conflictPlataforma: conflict.plataforma,
          conflictFecha: conflict.fecha,
          conflictMessage: conflict.message,
        ),
      );
    } on AppException catch (err) {
      emit(
        state.copyWith(
          status: AuthStatusKind.unauthenticated,
          loading: false,
          errorMessage: err.message,
        ),
      );
    }
  }

  Future<void> _onForceCloseSession(
    AuthForceCloseSessionEvent event,
    Emitter<AuthState> emit,
  ) async {
    final String? correo = state.pendingCorreo;
    final String? password = state.pendingPassword;
    if (correo == null || password == null) {
      return;
    }
    emit(state.copyWith(loading: true, clearError: true, clearConflict: true));
    try {
      final PreAuthResult result = await _terminateSessions(
        correo: correo,
        password: password,
      );
      emit(
        state.copyWith(
          status: AuthStatusKind.otpRequired,
          loading: false,
          preAuthToken: result.preAuthToken,
          infoMessage: result.mensaje,
        ),
      );
    } on AppException catch (err) {
      emit(
        state.copyWith(
          status: AuthStatusKind.unauthenticated,
          loading: false,
          errorMessage: err.message,
        ),
      );
    }
  }

  void _onCancelConflict(
    AuthCancelConflictEvent event,
    Emitter<AuthState> emit,
  ) {
    emit(
      state.copyWith(
        status: AuthStatusKind.unauthenticated,
        clearConflict: true,
        clearError: true,
      ),
    );
  }

  Future<void> _onOtpSubmitted(
    AuthOtpSubmittedEvent event,
    Emitter<AuthState> emit,
  ) async {
    final String? preAuth = state.preAuthToken;
    if (preAuth == null) {
      return;
    }
    emit(state.copyWith(loading: true, clearError: true, clearInfo: true));
    try {
      final UserSession session = await _verifyOtp(
        preAuthToken: preAuth,
        codigo: event.codigo,
      );
      emit(
        state.copyWith(
          status: AuthStatusKind.authenticated,
          loading: false,
          session: session,
        ),
      );
    } on AppException catch (err) {
      emit(
        state.copyWith(
          status: AuthStatusKind.otpRequired,
          loading: false,
          errorMessage: err.message,
        ),
      );
    }
  }

  Future<void> _onOtpResendRequested(
    AuthOtpResendRequestedEvent event,
    Emitter<AuthState> emit,
  ) async {
    final String? preAuth = state.preAuthToken;
    if (preAuth == null) {
      return;
    }
    emit(state.copyWith(loading: true, clearError: true, clearInfo: true));
    try {
      await _verifyOtp.resend(preAuthToken: preAuth);
      emit(
        state.copyWith(
          loading: false,
          infoMessage: 'Nuevo código enviado a su correo.',
        ),
      );
    } on AppException catch (err) {
      emit(state.copyWith(loading: false, errorMessage: err.message));
    }
  }

  Future<void> _onLogoutRequested(
    AuthLogoutRequestedEvent event,
    Emitter<AuthState> emit,
  ) async {
    emit(state.copyWith(loading: true));
    await _logout();
    emit(const AuthState());
  }

  void _onSessionExpired(
    AuthSessionExpiredEvent event,
    Emitter<AuthState> emit,
  ) {
    emit(
      AuthState(
        errorMessage: event.reason,
      ),
    );
  }

  Future<void> _onRegisterClientRequested(
    AuthRegisterClientRequestedEvent event,
    Emitter<AuthState> emit,
  ) async {
    final RegisterClientUseCase? register = _registerClient;
    if (register == null) {
      return;
    }
    emit(
      state.copyWith(
        loading: true,
        clearError: true,
        clearInfo: true,
        clearRegistration: true,
      ),
    );
    try {
      final RegisteredClientResult result = await register(event.input);
      emit(
        state.copyWith(
          loading: false,
          registeredClient: result,
          infoMessage: 'Cliente registrado exitosamente',
        ),
      );
    } on AppException catch (err) {
      emit(
        state.copyWith(
          loading: false,
          errorMessage: err.message,
        ),
      );
    }
  }

  void _onClearRegistrationResult(
    AuthClearRegistrationResultEvent event,
    Emitter<AuthState> emit,
  ) {
    emit(
      state.copyWith(
        clearError: true,
        clearInfo: true,
        clearRegistration: true,
      ),
    );
  }
}
