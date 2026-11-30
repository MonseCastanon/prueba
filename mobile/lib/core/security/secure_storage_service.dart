import 'dart:convert';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

abstract class SecureStoragePort {
  Future<void> write({required String key, required String? value});
  Future<String?> read({required String key});
  Future<void> delete({required String key});
}

class FlutterSecureStorageAdapter implements SecureStoragePort {
  FlutterSecureStorageAdapter([FlutterSecureStorage? storage])
      : _storage = storage ??
            const FlutterSecureStorage(
              aOptions: AndroidOptions(encryptedSharedPreferences: true),
            );

  final FlutterSecureStorage _storage;

  @override
  Future<void> write({required String key, required String? value}) {
    return _storage.write(key: key, value: value);
  }

  @override
  Future<String?> read({required String key}) {
    return _storage.read(key: key);
  }

  @override
  Future<void> delete({required String key}) {
    return _storage.delete(key: key);
  }
}

class SecureStorageService {
  SecureStorageService(this._port);

  final SecureStoragePort _port;

  static const String _tokenKey = 'auth_jwt_token';
  static const String _sessionKey = 'auth_user_session_json';

  Future<void> saveToken(String token) {
    return _port.write(key: _tokenKey, value: token);
  }

  Future<String?> readToken() {
    return _port.read(key: _tokenKey);
  }

  Future<void> saveSessionJson(Map<String, Object?> sessionMap) {
    return _port.write(key: _sessionKey, value: jsonEncode(sessionMap));
  }

  Future<Map<String, Object?>?> readSessionJson() async {
    final String? raw = await _port.read(key: _sessionKey);
    if (raw == null || raw.isEmpty) {
      return null;
    }
    try {
      final Object? decoded = jsonDecode(raw);
      if (decoded is Map<String, Object?>) {
        return decoded;
      }
      return null;
    } catch (_) {
      return null;
    }
  }

  Future<void> clearAll() async {
    await _port.delete(key: _tokenKey);
    await _port.delete(key: _sessionKey);
  }
}
