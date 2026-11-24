class FormValidators {
  FormValidators._();

  static final RegExp _emailRegex = RegExp(r'^[^\s@]+@[^\s@]+\.[^\s@]+$');
  static final RegExp _otpRegex = RegExp(r'^\d{6}$');
  static final RegExp _pinRegex = RegExp(r'^\d{4,6}$');
  static final RegExp _accountRegex = RegExp(r'^\d{10,20}$');

  static String? validateEmail(String? value) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty || !_emailRegex.hasMatch(clean)) {
      return 'Ingrese un correo electrónico válido.';
    }
    return null;
  }

  static String? validatePassword(String? value) {
    final String clean = value ?? '';
    if (clean.length < 4) {
      return 'La contraseña es obligatoria.';
    }
    return null;
  }

  static String? validateOtp(String? value) {
    final String clean = (value ?? '').trim();
    if (!_otpRegex.hasMatch(clean)) {
      return 'El código OTP debe tener 6 dígitos numéricos.';
    }
    return null;
  }

  static String? validatePin(String? value) {
    final String clean = (value ?? '').trim();
    if (!_pinRegex.hasMatch(clean)) {
      return 'El PIN debe tener entre 4 y 6 dígitos numéricos.';
    }
    return null;
  }

  static String? validateAccount(String? value) {
    final String clean = (value ?? '').trim();
    if (!_accountRegex.hasMatch(clean)) {
      return 'La cuenta debe tener entre 10 y 20 dígitos.';
    }
    return null;
  }

  static String? validateReference(String? value) {
    final String clean = (value ?? '').trim();
    if (clean.length < 4 || clean.length > 100) {
      return 'Ingrese una referencia válida (4 a 100 caracteres).';
    }
    return null;
  }
}
