class FormValidators {
  FormValidators._();

  static final RegExp _emailRegex = RegExp(r'^[^\s@]+@[^\s@]+\.[^\s@]+$');
  static final RegExp _otpRegex = RegExp(r'^\d{6}$');
  static final RegExp _pinRegex = RegExp(r'^\d{4,6}$');
  static final RegExp _accountRegex = RegExp(r'^\d{10,20}$');
  static final RegExp _nameRegex =
      RegExp(r'^[a-zA-ZáéíóúÁÉÍÓÚñÑ]+( [a-zA-ZáéíóúÁÉÍÓÚñÑ]+)*$');
  static final RegExp _curpRegex =
      RegExp(r'^[A-Z]{4}[0-9]{6}[HM][A-Z]{5}[A-Z0-9]{2}$');
  static final RegExp _rfcRegex = RegExp(r'^[A-ZÑ&]{4}[0-9]{6}[A-Z0-9]{3}$');
  static final RegExp _phone10Regex = RegExp(r'^[0-9]{10}$');
  static final RegExp _generalTextRegex =
      RegExp(r'^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,/()&-]+$');
  static final RegExp _streetRegex =
      RegExp(r"^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,#/()'-]+$");
  static final RegExp _extIntRegex = RegExp(r'^\d{1,5}$');
  static final RegExp _stateRegex =
      RegExp(r"^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,/()'-]+$");
  static final RegExp _cpRegex = RegExp(r'^[0-9]{5}$');
  static final RegExp _strongPasswordRegex = RegExp(
    r'^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&._-])[A-Za-z\d@$!%*?&._-]{8,64}$',
  );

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

  static String? validatePersonName(
    String? value, {
    required String fieldLabel,
    bool required = true,
  }) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty) {
      return required ? '$fieldLabel es obligatorio.' : null;
    }
    if ((required && clean.length < 2) ||
        clean.length > 50 ||
        !_nameRegex.hasMatch(clean)) {
      return '$fieldLabel solo debe contener letras.';
    }
    return null;
  }

  static String? validateAdultBirthDate(String? value) {
    final String clean = (value ?? '').trim();
    final DateTime? parsed = DateTime.tryParse(clean);
    if (parsed == null) {
      return 'Ingrese fecha válida (AAAA-MM-DD).';
    }
    final DateTime today = DateTime.now();
    int age = today.year - parsed.year;
    if (today.month < parsed.month ||
        (today.month == parsed.month && today.day < parsed.day)) {
      age -= 1;
    }
    if (age < 18) {
      return 'El solicitante debe ser mayor de 18 años.';
    }
    return null;
  }

  static String? validateCurp(String? value) {
    final String clean = (value ?? '').trim().toUpperCase();
    if (!_curpRegex.hasMatch(clean)) {
      return 'Formato de CURP inválido (18 caracteres).';
    }
    return null;
  }

  static String? validateRfc(String? value) {
    final String clean = (value ?? '').trim().toUpperCase();
    if (!_rfcRegex.hasMatch(clean)) {
      return 'Formato de RFC inválido (13 caracteres).';
    }
    return null;
  }

  static String? validatePhone10(String? value, {bool required = true}) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty) {
      return required ? 'El teléfono es obligatorio.' : null;
    }
    if (!_phone10Regex.hasMatch(clean)) {
      return 'Debe contener exactamente 10 dígitos numéricos.';
    }
    return null;
  }

  static String? validateGeneralText(String? value, String label) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty || !_generalTextRegex.hasMatch(clean)) {
      return '$label es obligatorio y sin símbolos especiales.';
    }
    return null;
  }

  static String? validateStreet(String? value) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty || !_streetRegex.hasMatch(clean)) {
      return 'La calle es obligatoria.';
    }
    return null;
  }

  static String? validateExtIntNumber(String? value, {bool required = true}) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty) {
      return required ? 'El número exterior es obligatorio.' : null;
    }
    final int? parsed = int.tryParse(clean);
    if (!_extIntRegex.hasMatch(clean) ||
        parsed == null ||
        parsed < 1 ||
        parsed > 99999) {
      return 'Ingrese un número válido (rango estándar 1 a 99999, sin letras).';
    }
    return null;
  }

  static String? validateStateName(String? value) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty || !_stateRegex.hasMatch(clean)) {
      return 'El estado es obligatorio y solo debe contener letras.';
    }
    return null;
  }

  static String? validateMunicipalityName(String? value) {
    final String clean = (value ?? '').trim();
    if (clean.isEmpty || !_stateRegex.hasMatch(clean)) {
      return 'El municipio o alcaldía es obligatorio y solo debe contener letras.';
    }
    return null;
  }

  static String? validatePostalCode(String? value) {
    final String clean = (value ?? '').trim();
    if (!_cpRegex.hasMatch(clean)) {
      return 'El código postal debe tener 5 dígitos.';
    }
    return null;
  }

  static String? validatePositiveIncome(String? value) {
    final String clean = (value ?? '').trim();
    final double? amount = double.tryParse(clean);
    if (amount == null || amount <= 0) {
      return 'El ingreso mensual debe ser mayor a cero.';
    }
    return null;
  }

  static String? validateStrongPassword(String? value) {
    final String clean = value ?? '';
    if (!_strongPasswordRegex.hasMatch(clean)) {
      return 'Mínimo 8 caracteres con mayúscula, minúscula, número y símbolo.';
    }
    return null;
  }
}
