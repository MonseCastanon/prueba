import '../entities/registration_data.dart';
import '../repositories/auth_repository.dart';

class RegisterClientUseCase {
  const RegisterClientUseCase(this._repository);

  final AuthRepository _repository;

  Future<RegisteredClientResult> call(RegistrationInput input) {
    return _repository.registerClient(input);
  }
}
