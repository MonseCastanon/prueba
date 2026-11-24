import '../entities/auth_status.dart';
import '../repositories/auth_repository.dart';

class TerminateOtherSessionsUseCase {
  const TerminateOtherSessionsUseCase(this._repository);

  final AuthRepository _repository;

  Future<PreAuthResult> call({
    required String correo,
    required String password,
  }) {
    return _repository.terminateOtherSessionsAndLogin(
      correo: correo,
      password: password,
    );
  }
}
