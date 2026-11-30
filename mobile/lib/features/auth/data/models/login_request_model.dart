class LoginRequestModel {
  const LoginRequestModel({
    required this.correo,
    required this.password,
    this.plataforma = 'MOBILE',
  });

  final String correo;
  final String password;
  final String plataforma;

  Map<String, Object?> toJson() {
    return <String, Object?>{
      'correo': correo.trim(),
      'password': password,
      'plataforma': plataforma,
    };
  }
}
