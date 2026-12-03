import '../entities/user_session.dart';
import '../repositories/auth_repository.dart';

class LogoutUseCase {
  const LogoutUseCase(this._repository);

  final AuthRepository _repository;

  Future<void> call() {
    return _repository.logout();
  }

  Future<UserSession?> restoreSession() {
    return _repository.getRestoredSession();
  }
}
