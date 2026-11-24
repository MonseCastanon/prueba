class OtpValidationModel {
  const OtpValidationModel({
    required this.preAuthToken,
    required this.codigo,
  });

  final String preAuthToken;
  final String codigo;

  Map<String, Object?> toJson() {
    return <String, Object?>{
      'preAuthToken': preAuthToken,
      'codigo': codigo.trim(),
    };
  }
}
