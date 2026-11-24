import '../entities/auth_status.dart';
import '../repositories/auth_repository.dart';

class LoginUseCase {
  const LoginUseCase(this._repository);

  final AuthRepository _repository;

  Future<PreAuthResult> call({
    required String correo,
    required String password,
  }) {
    return _repository.login(correo: correo, password: password);
  }
}
