import '../../../../core/security/secure_storage_service.dart';
import '../models/login_response_model.dart';

abstract class AuthLocalDataSource {
  Future<void> cacheSession(LoginResponseModel session);
  Future<LoginResponseModel?> getCachedSession();
  Future<void> clearSession();
}

class AuthLocalDataSourceImpl implements AuthLocalDataSource {
  const AuthLocalDataSourceImpl(this._storage);

  final SecureStorageService _storage;

  @override
  Future<void> cacheSession(LoginResponseModel session) async {
    await _storage.saveToken(session.token);
    await _storage.saveSessionJson(session.toJson());
  }

  @override
  Future<LoginResponseModel?> getCachedSession() async {
    final Map<String, Object?>? json = await _storage.readSessionJson();
    if (json == null) {
      return null;
    }
    final LoginResponseModel model = LoginResponseModel.fromJson(json);
    if (model.token.isEmpty) {
      return null;
    }
    return model;
  }

  @override
  Future<void> clearSession() {
    return _storage.clearAll();
  }
}
