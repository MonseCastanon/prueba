import '../entities/user_session.dart';
import '../repositories/auth_repository.dart';

class VerifyOtpUseCase {
  const VerifyOtpUseCase(this._repository);

  final AuthRepository _repository;

  Future<UserSession> call({
    required String preAuthToken,
    required String codigo,
  }) {
    return _repository.verifyOtp(
      preAuthToken: preAuthToken,
      codigo: codigo,
    );
  }

  Future<void> resend({required String preAuthToken}) {
    return _repository.resendOtp(preAuthToken: preAuthToken);
  }
}
