import '../../domain/entities/auth_status.dart';
import '../../domain/entities/registration_data.dart';
import '../../domain/entities/user_session.dart';
import '../../domain/repositories/auth_repository.dart';
import '../datasources/auth_local_data_source.dart';
import '../datasources/auth_remote_data_source.dart';
import '../models/login_request_model.dart';
import '../models/login_response_model.dart';
import '../models/otp_validation_model.dart';
import '../models/register_client_model.dart';

class AuthRepositoryImpl implements AuthRepository {
  const AuthRepositoryImpl({
    required AuthRemoteDataSource remoteDataSource,
    required AuthLocalDataSource localDataSource,
  })  : _remote = remoteDataSource,
        _local = localDataSource;

  final AuthRemoteDataSource _remote;
  final AuthLocalDataSource _local;

  @override
  Future<PreAuthResult> login({
    required String correo,
    required String password,
  }) {
    return _remote.login(
      LoginRequestModel(correo: correo, password: password),
    );
  }

  @override
  Future<PreAuthResult> terminateOtherSessionsAndLogin({
    required String correo,
    required String password,
  }) {
    return _remote.forceCloseSessions(
      LoginRequestModel(correo: correo, password: password),
    );
  }

  @override
  Future<UserSession> verifyOtp({
    required String preAuthToken,
    required String codigo,
  }) async {
    final LoginResponseModel session = await _remote.verifyOtp(
      OtpValidationModel(preAuthToken: preAuthToken, codigo: codigo),
    );
    await _local.cacheSession(session);
    return session;
  }

  @override
  Future<void> resendOtp({required String preAuthToken}) {
    return _remote.resendOtp(preAuthToken);
  }

  @override
  Future<UserSession?> getRestoredSession() {
    return _local.getCachedSession();
  }

  @override
  Future<void> logout() async {
    try {
      await _remote.logout();
    } catch (_) {
      // Incluso si el servidor falla o ya revocó el token, limpiamos local.
    } finally {
      await _local.clearSession();
    }
  }

  @override
  Future<RegisteredClientResult> registerClient(RegistrationInput input) {
    return _remote.registerClient(RegisterClientRequestModel(input));
  }
}
