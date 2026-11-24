import 'package:equatable/equatable.dart';

enum AuthStatusKind {
  unauthenticated,
  otpRequired,
  conflictDetected,
  authenticated,
}

class PreAuthResult extends Equatable {
  const PreAuthResult({
    required this.preAuthToken,
    required this.expiresIn,
    required this.mensaje,
  });

  final String preAuthToken;
  final int expiresIn;
  final String mensaje;

  @override
  List<Object?> get props => <Object?>[preAuthToken, expiresIn, mensaje];
}
