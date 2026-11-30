import '../entities/auth_status.dart';
import '../entities/registration_data.dart';
import '../entities/user_session.dart';

abstract class AuthRepository {
  Future<PreAuthResult> login({
    required String correo,
    required String password,
  });

  Future<PreAuthResult> terminateOtherSessionsAndLogin({
    required String correo,
    required String password,
  });

  Future<UserSession> verifyOtp({
    required String preAuthToken,
    required String codigo,
  });

  Future<void> resendOtp({required String preAuthToken});

  Future<UserSession?> getRestoredSession();

  Future<void> logout();

  Future<RegisteredClientResult> registerClient(RegistrationInput input);
}
