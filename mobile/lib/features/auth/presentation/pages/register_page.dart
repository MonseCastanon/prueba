import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/constants/onboarding_catalog_constants.dart';
import '../../../../core/di/injection_container.dart';
import '../../../../core/error/exceptions.dart';
import '../../../../core/validators/form_validators.dart';
import '../../data/datasources/auth_remote_data_source.dart';
import '../../domain/entities/registration_data.dart';
import '../bloc/auth_bloc.dart';
import '../bloc/auth_event.dart';
import '../bloc/auth_state.dart';
import '../widgets/searchable_catalog_field.dart';

class RegisterPage extends StatefulWidget {
  const RegisterPage({super.key});

  @override
  State<RegisterPage> createState() => _RegisterPageState();
}

class _RegisterPageState extends State<RegisterPage> {
  static const int _totalSteps = 4;

  static final List<TextInputFormatter> _lettersOnlyFormatters =
      <TextInputFormatter>[
    FilteringTextInputFormatter.allow(RegExp(r'[a-zA-ZáéíóúÁÉÍÓÚñÑ ]')),
  ];

  int _currentStep = 1;
  bool _slidingForward = true;
  String? _validationError;
  String? _invalidFieldKey;

  // Catálogos dinámicos
  List<String> _estadosCatalogo =
      OnboardingCatalogConstants.estadosMexicoFallback;
  List<String> _municipiosCatalogo = const <String>[];
  List<String> _coloniasCatalogo = const <String>[];
  List<String> _callesCatalogo =
      OnboardingCatalogConstants.vialidadesSugeridas;
  bool _verifyingCp = false;
  bool _cpVerified = false;
  String? _cpFeedbackMessage;
  bool _cpFeedbackIsError = false;

  // 1. Datos Personales
  final TextEditingController _nombreCtrl = TextEditingController();
  final TextEditingController _segundoNombreCtrl = TextEditingController();
  final TextEditingController _apellidoPaternoCtrl = TextEditingController();
  final TextEditingController _apellidoMaternoCtrl = TextEditingController();
  final TextEditingController _fechaNacimientoCtrl = TextEditingController();
  final TextEditingController _curpCtrl = TextEditingController();
  final TextEditingController _rfcCtrl = TextEditingController();
  String _sexo = 'M';
  String _estadoCivil = 'SOLTERO';

  // 2. Contacto y Laboral
  final TextEditingController _correoCtrl = TextEditingController();
  final TextEditingController _emailOtpCtrl = TextEditingController();
  bool _emailCodeSent = false;
  bool _emailVerified = false;
  bool _sendingEmailCode = false;
  bool _verifyingEmailCode = false;
  String? _emailVerifiedMessage;
  final TextEditingController _telefonoCtrl = TextEditingController();
  final TextEditingController _telefonoAltCtrl = TextEditingController();
  final TextEditingController _ocupacionCtrl = TextEditingController();
  final TextEditingController _empresaCtrl = TextEditingController();
  final TextEditingController _ingresoCtrl = TextEditingController();

  // 3. Domicilio
  final TextEditingController _calleCtrl = TextEditingController();
  final TextEditingController _numExteriorCtrl = TextEditingController();
  final TextEditingController _numInteriorCtrl = TextEditingController();
  final TextEditingController _coloniaCtrl = TextEditingController();
  final TextEditingController _municipioCtrl = TextEditingController();
  final TextEditingController _estadoCtrl = TextEditingController();
  final TextEditingController _cpCtrl = TextEditingController();

  // 4. Seguridad
  final TextEditingController _passwordCtrl = TextEditingController();
  final TextEditingController _confirmPasswordCtrl = TextEditingController();
  final TextEditingController _pinCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _loadInitialEstadosCatalog();
  }

  Future<void> _loadInitialEstadosCatalog() async {
    if (!sl.isRegistered<AuthRemoteDataSource>()) {
      return;
    }
    final List<String> remoteEstados =
        await sl<AuthRemoteDataSource>().fetchEstadosMexico();
    final List<String> remoteCalles =
        await sl<AuthRemoteDataSource>().fetchCallesCatalogo();
    if (mounted) {
      setState(() {
        if (remoteEstados.isNotEmpty) {
          _estadosCatalogo = remoteEstados;
        }
        if (remoteCalles.isNotEmpty) {
          _callesCatalogo = remoteCalles;
        }
      });
    }
  }

  Future<void> _onEstadoChanged(String estadoValue) async {
    _clearFieldError('reg_estado_field');
    final String clean = estadoValue.trim();
    if (clean.length < 2) {
      setState(() {
        _municipiosCatalogo = const <String>[];
      });
      return;
    }

    if (sl.isRegistered<AuthRemoteDataSource>()) {
      final List<String> remoteMuns =
          await sl<AuthRemoteDataSource>().fetchMunicipiosPorEstado(clean);
      if (mounted && remoteMuns.isNotEmpty) {
        setState(() {
          _municipiosCatalogo = remoteMuns;
        });
        return;
      }
    }

    final MapEntry<String, List<String>>? localMatch =
        OnboardingCatalogConstants.municipiosFallbackPorEstado.entries
            .cast<MapEntry<String, List<String>>?>()
            .firstWhere(
              (MapEntry<String, List<String>>? e) =>
                  e != null && e.key.toLowerCase() == clean.toLowerCase(),
              orElse: () => null,
            );
    if (mounted) {
      setState(() {
        _municipiosCatalogo = localMatch?.value ?? const <String>[];
      });
    }
  }

  Future<void> _onCodigoPostalChanged(String cpValue) async {
    _clearFieldError('reg_cp_field');
    final String cleanCp = cpValue.trim();
    if (cleanCp.length != 5) {
      setState(() {
        _verifyingCp = false;
        _cpVerified = false;
        _cpFeedbackMessage = null;
        _cpFeedbackIsError = false;
        _estadoCtrl.clear();
        _municipioCtrl.clear();
        _coloniaCtrl.clear();
        _coloniasCatalogo = const <String>[];
      });
      return;
    }
    if (!sl.isRegistered<AuthRemoteDataSource>()) {
      return;
    }
    setState(() {
      _verifyingCp = true;
      _cpVerified = false;
      _cpFeedbackMessage = null;
      _cpFeedbackIsError = false;
    });
    final List<Map<String, String>> items =
        await sl<AuthRemoteDataSource>().fetchInfoPorCodigoPostal(cleanCp);
    if (!mounted) {
      return;
    }
    if (items.isEmpty) {
      setState(() {
        _verifyingCp = false;
        _cpVerified = false;
        _cpFeedbackIsError = true;
        _cpFeedbackMessage =
            'El código postal ingresado no existe o no pudo verificarse.';
        _estadoCtrl.clear();
        _municipioCtrl.clear();
        _coloniaCtrl.clear();
        _coloniasCatalogo = const <String>[];
      });
      return;
    }
    final Map<String, String> first = items.first;
    final String estadoResp = (first['estadoNombre'] ?? '').trim();
    final String munResp = (first['municipioAlcaldia'] ?? '').trim();
    final List<String> colonias = items
        .map((Map<String, String> m) => (m['colonia'] ?? '').trim())
        .where((String c) => c.isNotEmpty)
        .toSet()
        .toList();

    setState(() {
      _verifyingCp = false;
      _cpVerified = true;
      _cpFeedbackIsError = false;
      _cpFeedbackMessage =
          'Código postal verificado: $munResp, $estadoResp.';
      if (estadoResp.isNotEmpty) {
        if (!_estadosCatalogo.contains(estadoResp)) {
          _estadosCatalogo = <String>[estadoResp, ..._estadosCatalogo];
        }
        _estadoCtrl.text = estadoResp;
      }
      if (munResp.isNotEmpty) {
        if (!_municipiosCatalogo.contains(munResp)) {
          _municipiosCatalogo = <String>[munResp, ..._municipiosCatalogo];
        }
        _municipioCtrl.text = munResp;
      }
      _coloniasCatalogo = colonias;
      if (colonias.length == 1) {
        _coloniaCtrl.text = colonias.first;
      } else if (!colonias.contains(_coloniaCtrl.text.trim())) {
        _coloniaCtrl.clear();
      }
      if (_invalidFieldKey == 'reg_estado_field' ||
          _invalidFieldKey == 'reg_municipio_field' ||
          _invalidFieldKey == 'reg_cp_field') {
        _invalidFieldKey = null;
      }
    });
    if (estadoResp.isNotEmpty) {
      await _onEstadoChanged(estadoResp);
    }
    final List<String> calles =
        await sl<AuthRemoteDataSource>().fetchCallesCatalogo(
      codigoPostal: cleanCp,
      estado: estadoResp,
      municipio: munResp,
    );
    if (mounted && calles.isNotEmpty) {
      setState(() {
        _callesCatalogo = calles;
      });
    }
  }

  @override
  void dispose() {
    _nombreCtrl.dispose();
    _segundoNombreCtrl.dispose();
    _apellidoPaternoCtrl.dispose();
    _apellidoMaternoCtrl.dispose();
    _fechaNacimientoCtrl.dispose();
    _curpCtrl.dispose();
    _rfcCtrl.dispose();
    _correoCtrl.dispose();
    _emailOtpCtrl.dispose();
    _telefonoCtrl.dispose();
    _telefonoAltCtrl.dispose();
    _ocupacionCtrl.dispose();
    _empresaCtrl.dispose();
    _ingresoCtrl.dispose();
    _calleCtrl.dispose();
    _numExteriorCtrl.dispose();
    _numInteriorCtrl.dispose();
    _coloniaCtrl.dispose();
    _municipioCtrl.dispose();
    _estadoCtrl.dispose();
    _cpCtrl.dispose();
    _passwordCtrl.dispose();
    _confirmPasswordCtrl.dispose();
    _pinCtrl.dispose();
    super.dispose();
  }

  void _clearFieldError(String keyName) {
    if (_invalidFieldKey == keyName) {
      setState(() {
        _invalidFieldKey = null;
      });
    }
  }

  String? _fieldErrorFor(String keyName) {
    return _invalidFieldKey == keyName ? _validationError : null;
  }

  Future<void> _sendEmailVerificationCode() async {
    final String? emailErr = FormValidators.validateEmail(_correoCtrl.text);
    if (emailErr != null) {
      setState(() {
        _validationError = emailErr;
        _invalidFieldKey = 'reg_correo_field';
      });
      return;
    }

    setState(() {
      _sendingEmailCode = true;
      _validationError = null;
      _invalidFieldKey = null;
      _emailVerifiedMessage = null;
    });

    try {
      if (sl.isRegistered<AuthRemoteDataSource>()) {
        await sl<AuthRemoteDataSource>()
            .sendRegistrationEmailCode(_correoCtrl.text);
      }
      if (!mounted) {
        return;
      }
      setState(() {
        _sendingEmailCode = false;
        _emailCodeSent = true;
        _emailVerified = false;
        _emailVerifiedMessage =
            'Se envió un código de verificación de 6 dígitos a su correo electrónico.';
      });
    } on AppException catch (e) {
      if (!mounted) {
        return;
      }
      setState(() {
        _sendingEmailCode = false;
        _validationError = e.message;
        _invalidFieldKey = 'reg_correo_field';
      });
    } catch (_) {
      if (!mounted) {
        return;
      }
      setState(() {
        _sendingEmailCode = false;
        _validationError =
            'No fue posible enviar el código de verificación al correo.';
        _invalidFieldKey = 'reg_correo_field';
      });
    }
  }

  Future<void> _verifyEmailOtpCode() async {
    final String? otpErr = FormValidators.validateOtp(_emailOtpCtrl.text);
    if (otpErr != null) {
      setState(() {
        _validationError = otpErr;
        _invalidFieldKey = 'reg_correo_otp_field';
      });
      return;
    }

    setState(() {
      _verifyingEmailCode = true;
      _validationError = null;
      _invalidFieldKey = null;
    });

    try {
      if (sl.isRegistered<AuthRemoteDataSource>()) {
        await sl<AuthRemoteDataSource>().verifyRegistrationEmailCode(
          _correoCtrl.text,
          _emailOtpCtrl.text,
        );
      }
      if (!mounted) {
        return;
      }
      setState(() {
        _verifyingEmailCode = false;
        _emailVerified = true;
        _emailVerifiedMessage = 'Correo verificado correctamente.';
      });
    } on AppException catch (e) {
      if (!mounted) {
        return;
      }
      setState(() {
        _verifyingEmailCode = false;
        _validationError = e.message;
        _invalidFieldKey = 'reg_correo_otp_field';
      });
    } catch (_) {
      if (!mounted) {
        return;
      }
      setState(() {
        _verifyingEmailCode = false;
        _validationError = 'Código de verificación inválido o expirado.';
        _invalidFieldKey = 'reg_correo_otp_field';
      });
    }
  }

  (String, String)? _validateStep(int step) {
    if (step == 1) {
      final String? e1 = FormValidators.validatePersonName(
        _nombreCtrl.text,
        fieldLabel: 'El nombre',
      );
      if (e1 != null) return (e1, 'reg_nombre_field');

      final String? e2 = FormValidators.validatePersonName(
        _segundoNombreCtrl.text,
        fieldLabel: 'El segundo nombre',
        required: false,
      );
      if (e2 != null) return (e2, 'reg_segundo_nombre_field');

      final String? e3 = FormValidators.validatePersonName(
        _apellidoPaternoCtrl.text,
        fieldLabel: 'El apellido paterno',
      );
      if (e3 != null) return (e3, 'reg_apellido_paterno_field');

      final String? e4 = FormValidators.validatePersonName(
        _apellidoMaternoCtrl.text,
        fieldLabel: 'El apellido materno',
      );
      if (e4 != null) return (e4, 'reg_apellido_materno_field');

      final String? e5 =
          FormValidators.validateAdultBirthDate(_fechaNacimientoCtrl.text);
      if (e5 != null) return (e5, 'reg_fecha_nacimiento_field');

      final String? e6 = FormValidators.validateCurp(_curpCtrl.text);
      if (e6 != null) return (e6, 'reg_curp_field');

      final String? e7 = FormValidators.validateRfc(_rfcCtrl.text);
      if (e7 != null) return (e7, 'reg_rfc_field');

      return null;
    }
    if (step == 2) {
      final String? e1 = FormValidators.validateEmail(_correoCtrl.text);
      if (e1 != null) return (e1, 'reg_correo_field');

      if (!_emailVerified) {
        return (
          'Debe verificar que su correo electrónico exista mediante el código enviado.',
          _emailCodeSent ? 'reg_correo_otp_field' : 'reg_correo_field',
        );
      }

      final String? e2 = FormValidators.validatePhone10(_telefonoCtrl.text);
      if (e2 != null) return (e2, 'reg_telefono_field');

      final String? e3 = FormValidators.validatePhone10(
        _telefonoAltCtrl.text,
        required: false,
      );
      if (e3 != null) return (e3, 'reg_telefono_alt_field');

      final String? e4 = FormValidators.validateGeneralText(
        _ocupacionCtrl.text,
        'La ocupación',
      );
      if (e4 != null) return (e4, 'reg_ocupacion_field');

      final String? e5 =
          FormValidators.validateGeneralText(_empresaCtrl.text, 'La empresa');
      if (e5 != null) return (e5, 'reg_empresa_field');

      final String? e6 =
          FormValidators.validatePositiveIncome(_ingresoCtrl.text);
      if (e6 != null) return (e6, 'reg_ingreso_field');

      return null;
    }
    if (step == 3) {
      final String? eCp = FormValidators.validatePostalCode(_cpCtrl.text);
      if (eCp != null) return (eCp, 'reg_cp_field');

      if (_verifyingCp) {
        return (
          'Espere mientras verificamos el código postal.',
          'reg_cp_field',
        );
      }

      if (!_cpVerified) {
        return (
          'El código postal debe verificarse correctamente para rellenar su domicilio.',
          'reg_cp_field',
        );
      }

      final String? eEstado = FormValidators.validateStateName(_estadoCtrl.text);
      if (eEstado != null) return (eEstado, 'reg_estado_field');

      final String? eMun =
          FormValidators.validateMunicipalityName(_municipioCtrl.text);
      if (eMun != null) return (eMun, 'reg_municipio_field');

      final String? eCol =
          FormValidators.validateGeneralText(_coloniaCtrl.text, 'La colonia');
      if (eCol != null) return (eCol, 'reg_colonia_field');

      final String? eCalle = FormValidators.validateStreet(_calleCtrl.text);
      if (eCalle != null) return (eCalle, 'reg_calle_field');

      final String? eExt =
          FormValidators.validateExtIntNumber(_numExteriorCtrl.text);
      if (eExt != null) return (eExt, 'reg_num_ext_field');

      final String? eInt = FormValidators.validateExtIntNumber(
        _numInteriorCtrl.text,
        required: false,
      );
      if (eInt != null) return (eInt, 'reg_num_int_field');

      return null;
    }
    final String? passErr =
        FormValidators.validateStrongPassword(_passwordCtrl.text);
    if (passErr != null) {
      return (passErr, 'reg_password_field');
    }
    if (_confirmPasswordCtrl.text != _passwordCtrl.text) {
      return (
        'La confirmación de contraseña no coincide.',
        'reg_confirm_password_field',
      );
    }
    final String? pinErr = FormValidators.validatePin(_pinCtrl.text);
    if (pinErr != null) {
      return (pinErr, 'reg_pin_field');
    }
    return null;
  }

  void _handlePreviousStep() {
    setState(() {
      _validationError = null;
      _invalidFieldKey = null;
      _slidingForward = false;
      if (_currentStep > 1) {
        _currentStep -= 1;
      }
    });
  }

  Future<void> _handleNextOrSubmit() async {
    if (_currentStep == 2 && !_emailVerified) {
      final String? emailErr = FormValidators.validateEmail(_correoCtrl.text);
      if (emailErr == null) {
        if (_emailCodeSent &&
            FormValidators.validateOtp(_emailOtpCtrl.text) == null) {
          await _verifyEmailOtpCode();
          if (!mounted || !_emailVerified) {
            return;
          }
        } else if (!_emailCodeSent) {
          await _sendEmailVerificationCode();
          return;
        }
      }
    }

    final (String, String)? err = _validateStep(_currentStep);
    if (err != null) {
      setState(() {
        _validationError = err.$1;
        _invalidFieldKey = err.$2;
      });
      return;
    }
    setState(() {
      _validationError = null;
      _invalidFieldKey = null;
    });

    if (_currentStep < _totalSteps) {
      setState(() {
        _slidingForward = true;
        _currentStep += 1;
      });
      return;
    }

    final RegistrationInput input = RegistrationInput(
      nombre: _nombreCtrl.text.trim(),
      segundoNombre: _segundoNombreCtrl.text.trim().isEmpty
          ? null
          : _segundoNombreCtrl.text.trim(),
      apellidoPaterno: _apellidoPaternoCtrl.text.trim(),
      apellidoMaterno: _apellidoMaternoCtrl.text.trim(),
      fechaNacimiento: _fechaNacimientoCtrl.text.trim(),
      curp: _curpCtrl.text.trim().toUpperCase(),
      rfc: _rfcCtrl.text.trim().toUpperCase(),
      sexo: _sexo,
      estadoCivil: _estadoCivil,
      correo: _correoCtrl.text.trim().toLowerCase(),
      telefonoMovil: _telefonoCtrl.text.trim(),
      telefonoAlternativo: _telefonoAltCtrl.text.trim().isEmpty
          ? null
          : _telefonoAltCtrl.text.trim(),
      ocupacion: _ocupacionCtrl.text.trim(),
      empresa: _empresaCtrl.text.trim(),
      ingresoMensual: double.tryParse(_ingresoCtrl.text.trim()) ?? 0,
      calle: _calleCtrl.text.trim(),
      numeroExterior: _numExteriorCtrl.text.trim(),
      numeroInterior: _numInteriorCtrl.text.trim().isEmpty
          ? null
          : _numInteriorCtrl.text.trim(),
      colonia: _coloniaCtrl.text.trim(),
      municipio: _municipioCtrl.text.trim(),
      estado: _estadoCtrl.text.trim(),
      codigoPostal: _cpCtrl.text.trim(),
      password: _passwordCtrl.text,
      pin: _pinCtrl.text.trim(),
    );

    context.read<AuthBloc>().add(AuthRegisterClientRequestedEvent(input: input));
  }

  void _returnToLogin() {
    context.read<AuthBloc>().add(const AuthClearRegistrationResultEvent());
    Navigator.of(context).pop();
  }

  Future<void> _selectBirthDate() async {
    final DateTime now = DateTime.now();
    final DateTime defaultAdultDate = DateTime(now.year - 18, now.month, now.day);
    final DateTime? currentParsed =
        DateTime.tryParse(_fechaNacimientoCtrl.text.trim());
    final DateTime initialDate = (currentParsed != null &&
            currentParsed.isBefore(defaultAdultDate) &&
            currentParsed.year >= 1920)
        ? currentParsed
        : defaultAdultDate;

    final DateTime? picked = await showDatePicker(
      context: context,
      initialDate: initialDate,
      firstDate: DateTime(1920),
      lastDate: defaultAdultDate,
      helpText: 'Seleccione su fecha de nacimiento',
      cancelText: 'Cancelar',
      confirmText: 'Aceptar',
    );

    if (picked != null && mounted) {
      final String yyyy = picked.year.toString().padLeft(4, '0');
      final String mm = picked.month.toString().padLeft(2, '0');
      final String dd = picked.day.toString().padLeft(2, '0');
      setState(() {
        _fechaNacimientoCtrl.text = '$yyyy-$mm-$dd';
        if (_invalidFieldKey == 'reg_fecha_nacimiento_field') {
          _invalidFieldKey = null;
        }
      });
    }
  }

  Widget _buildResponsiveFields(List<Widget> fields, {bool singleColumn = false}) {
    if (singleColumn) {
      return Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: <Widget>[
          for (int i = 0; i < fields.length; i++) ...<Widget>[
            if (i > 0) const SizedBox(height: 12),
            fields[i],
          ],
        ],
      );
    }

    return LayoutBuilder(
      builder: (BuildContext context, BoxConstraints constraints) {
        final bool twoCols = constraints.maxWidth >= 520;
        if (!twoCols) {
          return Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: <Widget>[
              for (int i = 0; i < fields.length; i++) ...<Widget>[
                if (i > 0) const SizedBox(height: 12),
                fields[i],
              ],
            ],
          );
        }

        final List<Widget> rows = <Widget>[];
        for (int i = 0; i < fields.length; i += 2) {
          final Widget left = Expanded(child: fields[i]);
          final Widget right = i + 1 < fields.length
              ? Expanded(child: fields[i + 1])
              : const Expanded(child: SizedBox.shrink());
          if (rows.isNotEmpty) {
            rows.add(const SizedBox(height: 12));
          }
          rows.add(
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: <Widget>[left, const SizedBox(width: 12), right],
            ),
          );
        }
        return Column(children: rows);
      },
    );
  }

  Widget _buildStepCard(bool loading) {
    String title;
    String subtitle;
    List<Widget> fields;
    bool singleCol = false;

    if (_currentStep == 1) {
      title = '1. Datos Personales';
      subtitle = 'Identificación oficial del titular';
      fields = <Widget>[
        TextFormField(
          key: const Key('reg_nombre_field'),
          controller: _nombreCtrl,
          inputFormatters: _lettersOnlyFormatters,
          onChanged: (_) => _clearFieldError('reg_nombre_field'),
          decoration: InputDecoration(
            labelText: 'Nombre *',
            errorText: _fieldErrorFor('reg_nombre_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_segundo_nombre_field'),
          controller: _segundoNombreCtrl,
          inputFormatters: _lettersOnlyFormatters,
          onChanged: (_) => _clearFieldError('reg_segundo_nombre_field'),
          decoration: InputDecoration(
            labelText: 'Segundo nombre (opcional)',
            errorText: _fieldErrorFor('reg_segundo_nombre_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_apellido_paterno_field'),
          controller: _apellidoPaternoCtrl,
          inputFormatters: _lettersOnlyFormatters,
          onChanged: (_) => _clearFieldError('reg_apellido_paterno_field'),
          decoration: InputDecoration(
            labelText: 'Apellido paterno *',
            errorText: _fieldErrorFor('reg_apellido_paterno_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_apellido_materno_field'),
          controller: _apellidoMaternoCtrl,
          inputFormatters: _lettersOnlyFormatters,
          onChanged: (_) => _clearFieldError('reg_apellido_materno_field'),
          decoration: InputDecoration(
            labelText: 'Apellido materno *',
            errorText: _fieldErrorFor('reg_apellido_materno_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_fecha_nacimiento_field'),
          controller: _fechaNacimientoCtrl,
          readOnly: true,
          onTap: loading ? null : _selectBirthDate,
          onChanged: (_) => _clearFieldError('reg_fecha_nacimiento_field'),
          decoration: InputDecoration(
            labelText: 'Fecha de nacimiento *',
            hintText: 'Seleccione en el calendario',
            errorText: _fieldErrorFor('reg_fecha_nacimiento_field'),
            suffixIcon: IconButton(
              key: const Key('reg_fecha_calendar_button'),
              tooltip: 'Abrir calendario',
              icon: const Icon(
                Icons.calendar_today_outlined,
                color: AppColors.primary,
              ),
              onPressed: loading ? null : _selectBirthDate,
            ),
          ),
          enabled: !loading,
        ),
        DropdownButtonFormField<String>(
          key: const Key('reg_sexo_dropdown'),
          initialValue: _sexo,
          decoration: const InputDecoration(labelText: 'Sexo *'),
          items: const <DropdownMenuItem<String>>[
            DropdownMenuItem<String>(value: 'M', child: Text('Masculino (M)')),
            DropdownMenuItem<String>(value: 'F', child: Text('Femenino (F)')),
            DropdownMenuItem<String>(value: 'X', child: Text('No binario (X)')),
          ],
          onChanged: loading
              ? null
              : (String? val) {
                  if (val != null) {
                    setState(() => _sexo = val);
                  }
                },
        ),
        TextFormField(
          key: const Key('reg_curp_field'),
          controller: _curpCtrl,
          textCapitalization: TextCapitalization.characters,
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.allow(RegExp(r'[a-zA-Z0-9]')),
            LengthLimitingTextInputFormatter(18),
          ],
          onChanged: (_) => _clearFieldError('reg_curp_field'),
          decoration: InputDecoration(
            labelText: 'CURP (18 caracteres) *',
            errorText: _fieldErrorFor('reg_curp_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_rfc_field'),
          controller: _rfcCtrl,
          textCapitalization: TextCapitalization.characters,
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.allow(RegExp(r'[a-zA-ZñÑ&0-9]')),
            LengthLimitingTextInputFormatter(13),
          ],
          onChanged: (_) => _clearFieldError('reg_rfc_field'),
          decoration: InputDecoration(
            labelText: 'RFC (13 caracteres) *',
            errorText: _fieldErrorFor('reg_rfc_field'),
          ),
          enabled: !loading,
        ),
        DropdownButtonFormField<String>(
          key: const Key('reg_estado_civil_dropdown'),
          initialValue: _estadoCivil,
          decoration: const InputDecoration(labelText: 'Estado civil *'),
          items: const <DropdownMenuItem<String>>[
            DropdownMenuItem<String>(
              value: 'SOLTERO',
              child: Text('Soltero(a)'),
            ),
            DropdownMenuItem<String>(
              value: 'CASADO',
              child: Text('Casado(a)'),
            ),
            DropdownMenuItem<String>(
              value: 'DIVORCIADO',
              child: Text('Divorciado(a)'),
            ),
            DropdownMenuItem<String>(value: 'VIUDO', child: Text('Viudo(a)')),
            DropdownMenuItem<String>(
              value: 'UNION_LIBRE',
              child: Text('Unión libre'),
            ),
          ],
          onChanged: loading
              ? null
              : (String? val) {
                  if (val != null) {
                    setState(() => _estadoCivil = val);
                  }
                },
        ),
      ];
    } else if (_currentStep == 2) {
      title = '2. Contacto y Laboral';
      subtitle = 'Medios de contacto e información económica';
      singleCol = true;
      fields = <Widget>[
        Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: <Widget>[
            TextFormField(
              key: const Key('reg_correo_field'),
              controller: _correoCtrl,
              keyboardType: TextInputType.emailAddress,
              onChanged: (_) {
                _clearFieldError('reg_correo_field');
                if (_emailVerified || _emailCodeSent) {
                  setState(() {
                    _emailVerified = false;
                    _emailCodeSent = false;
                    _emailOtpCtrl.clear();
                    _emailVerifiedMessage = null;
                  });
                }
              },
              decoration: InputDecoration(
                labelText: 'Correo electrónico *',
                errorText: _fieldErrorFor('reg_correo_field'),
                suffixIcon: Padding(
                  padding: const EdgeInsets.only(right: 6),
                  child: TextButton(
                    key: const Key('reg_send_email_code_button'),
                    onPressed:
                        (loading || _sendingEmailCode || _emailVerified)
                            ? null
                            : _sendEmailVerificationCode,
                    child: Text(
                      _emailVerified
                          ? 'Verificado'
                          : _sendingEmailCode
                              ? 'Enviando...'
                              : _emailCodeSent
                                  ? 'Reenviar'
                                  : 'Enviar código',
                      style: const TextStyle(
                        fontWeight: FontWeight.w700,
                        fontSize: 12.5,
                      ),
                    ),
                  ),
                ),
              ),
              enabled: !loading && !_sendingEmailCode,
            ),
            if (_emailVerifiedMessage != null) ...<Widget>[
              const SizedBox(height: 8),
              Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 12,
                  vertical: 8,
                ),
                decoration: BoxDecoration(
                  color: AppColors.primarySoft,
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: AppColors.primaryBorder),
                ),
                child: Row(
                  children: <Widget>[
                    Icon(
                      _emailVerified
                          ? Icons.check_circle_outline
                          : Icons.mail_outline,
                      size: 18,
                      color: AppColors.primary,
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        _emailVerifiedMessage!,
                        style: const TextStyle(
                          fontSize: 12.5,
                          fontWeight: FontWeight.w700,
                          color: AppColors.primary,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ],
        ),
        if (_emailCodeSent && !_emailVerified)
          TextFormField(
            key: const Key('reg_correo_otp_field'),
            controller: _emailOtpCtrl,
            keyboardType: TextInputType.number,
            inputFormatters: <TextInputFormatter>[
              FilteringTextInputFormatter.digitsOnly,
              LengthLimitingTextInputFormatter(6),
            ],
            onChanged: (_) => _clearFieldError('reg_correo_otp_field'),
            onFieldSubmitted: (_) => _verifyEmailOtpCode(),
            decoration: InputDecoration(
              labelText: 'Código de verificación (6 dígitos) *',
              errorText: _fieldErrorFor('reg_correo_otp_field'),
              suffixIcon: Padding(
                padding: const EdgeInsets.only(right: 6),
                child: TextButton(
                  key: const Key('reg_verify_email_code_button'),
                  onPressed: (loading || _verifyingEmailCode)
                      ? null
                      : _verifyEmailOtpCode,
                  child: Text(
                    _verifyingEmailCode ? 'Validando...' : 'Verificar correo',
                    style: const TextStyle(
                      fontWeight: FontWeight.w700,
                      fontSize: 12.5,
                    ),
                  ),
                ),
              ),
            ),
            enabled: !loading && !_verifyingEmailCode,
          ),
        TextFormField(
          key: const Key('reg_telefono_field'),
          controller: _telefonoCtrl,
          keyboardType: TextInputType.number,
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.digitsOnly,
            LengthLimitingTextInputFormatter(10),
          ],
          onChanged: (_) => _clearFieldError('reg_telefono_field'),
          decoration: InputDecoration(
            labelText: 'Teléfono móvil (10 dígitos) *',
            errorText: _fieldErrorFor('reg_telefono_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_telefono_alt_field'),
          controller: _telefonoAltCtrl,
          keyboardType: TextInputType.number,
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.digitsOnly,
            LengthLimitingTextInputFormatter(10),
          ],
          onChanged: (_) => _clearFieldError('reg_telefono_alt_field'),
          decoration: InputDecoration(
            labelText: 'Teléfono alternativo (opcional)',
            errorText: _fieldErrorFor('reg_telefono_alt_field'),
          ),
          enabled: !loading,
        ),
        SearchableCatalogField(
          fieldKey: const Key('reg_ocupacion_field'),
          controller: _ocupacionCtrl,
          labelText: 'Ocupación / Profesión *',
          hintText: 'Seleccione su profesión del catálogo',
          options: OnboardingCatalogConstants.ocupacionesSinco,
          strictCatalog: true,
          enabled: !loading,
          errorText: _fieldErrorFor('reg_ocupacion_field'),
          onChanged: (_) => _clearFieldError('reg_ocupacion_field'),
        ),
        TextFormField(
          key: const Key('reg_empresa_field'),
          controller: _empresaCtrl,
          onChanged: (_) => _clearFieldError('reg_empresa_field'),
          decoration: InputDecoration(
            labelText: 'Empresa *',
            errorText: _fieldErrorFor('reg_empresa_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_ingreso_field'),
          controller: _ingresoCtrl,
          keyboardType: const TextInputType.numberWithOptions(decimal: true),
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.allow(RegExp(r'[0-9.]')),
          ],
          onChanged: (_) => _clearFieldError('reg_ingreso_field'),
          decoration: InputDecoration(
            labelText: 'Ingreso mensual (MXN) *',
            errorText: _fieldErrorFor('reg_ingreso_field'),
          ),
          enabled: !loading,
        ),
      ];
    } else if (_currentStep == 3) {
      title = '3. Domicilio';
      subtitle = 'Dirección de residencia actual';
      fields = <Widget>[
        Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: <Widget>[
            TextFormField(
              key: const Key('reg_cp_field'),
              controller: _cpCtrl,
              keyboardType: TextInputType.number,
              inputFormatters: <TextInputFormatter>[
                FilteringTextInputFormatter.digitsOnly,
                LengthLimitingTextInputFormatter(5),
              ],
              onChanged: _onCodigoPostalChanged,
              decoration: InputDecoration(
                labelText: 'Código postal (5 dígitos) *',
                hintText: '03940',
                errorText: _fieldErrorFor('reg_cp_field'),
                suffixIcon: _verifyingCp
                    ? const Padding(
                        padding: EdgeInsets.all(12),
                        child: SizedBox(
                          width: 16,
                          height: 16,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        ),
                      )
                    : (_cpVerified
                        ? const Icon(
                            Icons.check_circle,
                            color: AppColors.primary,
                          )
                        : null),
              ),
              enabled: !loading,
            ),
            if (_cpFeedbackMessage != null) ...<Widget>[
              const SizedBox(height: 6),
              Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 10,
                  vertical: 6,
                ),
                decoration: BoxDecoration(
                  color: _cpFeedbackIsError
                      ? AppColors.dangerSoft
                      : AppColors.primarySoft,
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(
                    color: _cpFeedbackIsError
                        ? AppColors.dangerBorder
                        : AppColors.primaryBorder,
                  ),
                ),
                child: Text(
                  _cpFeedbackMessage!,
                  style: TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: _cpFeedbackIsError
                        ? AppColors.danger
                        : AppColors.primary,
                  ),
                ),
              ),
            ],
          ],
        ),
        SearchableCatalogField(
          fieldKey: const Key('reg_estado_field'),
          controller: _estadoCtrl,
          labelText: 'Estado *',
          hintText: 'Se rellena con el código postal',
          options: _estadosCatalogo,
          strictCatalog: true,
          enabled: !loading && _cpVerified,
          errorText: _fieldErrorFor('reg_estado_field'),
          onChanged: _onEstadoChanged,
        ),
        SearchableCatalogField(
          fieldKey: const Key('reg_municipio_field'),
          controller: _municipioCtrl,
          labelText: 'Municipio o Alcaldía *',
          hintText: 'Se rellena con el código postal',
          options: _municipiosCatalogo,
          strictCatalog: true,
          enabled: !loading && _cpVerified,
          errorText: _fieldErrorFor('reg_municipio_field'),
          onChanged: (_) => _clearFieldError('reg_municipio_field'),
        ),
        SearchableCatalogField(
          fieldKey: const Key('reg_colonia_field'),
          controller: _coloniaCtrl,
          labelText: 'Colonia *',
          hintText: 'Seleccione del catálogo del código postal',
          options: _coloniasCatalogo,
          strictCatalog: true,
          enabled: !loading && _cpVerified && _coloniasCatalogo.isNotEmpty,
          errorText: _fieldErrorFor('reg_colonia_field'),
          onChanged: (_) => _clearFieldError('reg_colonia_field'),
        ),
        SearchableCatalogField(
          fieldKey: const Key('reg_calle_field'),
          controller: _calleCtrl,
          labelText: 'Calle *',
          hintText: 'Seleccione una calle del catálogo',
          options: _callesCatalogo,
          strictCatalog: true,
          enabled: !loading,
          errorText: _fieldErrorFor('reg_calle_field'),
          onChanged: (_) => _clearFieldError('reg_calle_field'),
        ),
        TextFormField(
          key: const Key('reg_num_ext_field'),
          controller: _numExteriorCtrl,
          keyboardType: TextInputType.number,
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.digitsOnly,
            LengthLimitingTextInputFormatter(5),
          ],
          onChanged: (_) => _clearFieldError('reg_num_ext_field'),
          decoration: InputDecoration(
            labelText: 'Número exterior (1 - 99999) *',
            errorText: _fieldErrorFor('reg_num_ext_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_num_int_field'),
          controller: _numInteriorCtrl,
          keyboardType: TextInputType.number,
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.digitsOnly,
            LengthLimitingTextInputFormatter(5),
          ],
          onChanged: (_) => _clearFieldError('reg_num_int_field'),
          decoration: InputDecoration(
            labelText: 'Número interior (opcional)',
            errorText: _fieldErrorFor('reg_num_int_field'),
          ),
          enabled: !loading,
        ),
      ];
    } else {
      title = '4. Seguridad y PIN';
      subtitle = 'Credenciales de acceso y firma transaccional';
      singleCol = true;
      fields = <Widget>[
        TextFormField(
          key: const Key('reg_password_field'),
          controller: _passwordCtrl,
          obscureText: true,
          onChanged: (_) => _clearFieldError('reg_password_field'),
          decoration: InputDecoration(
            labelText: 'Contraseña *',
            errorText: _fieldErrorFor('reg_password_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_confirm_password_field'),
          controller: _confirmPasswordCtrl,
          obscureText: true,
          onChanged: (_) => _clearFieldError('reg_confirm_password_field'),
          decoration: InputDecoration(
            labelText: 'Confirmar contraseña *',
            errorText: _fieldErrorFor('reg_confirm_password_field'),
          ),
          enabled: !loading,
        ),
        TextFormField(
          key: const Key('reg_pin_field'),
          controller: _pinCtrl,
          obscureText: true,
          keyboardType: TextInputType.number,
          inputFormatters: <TextInputFormatter>[
            FilteringTextInputFormatter.digitsOnly,
            LengthLimitingTextInputFormatter(6),
          ],
          onChanged: (_) => _clearFieldError('reg_pin_field'),
          decoration: InputDecoration(
            labelText: 'PIN transaccional (4 a 6 dígitos) *',
            errorText: _fieldErrorFor('reg_pin_field'),
          ),
          enabled: !loading,
        ),
      ];
    }

    return Container(
      key: ValueKey<int>(_currentStep),
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: AppColors.surface,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppColors.border),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: <Widget>[
          Text(
            '$title — $subtitle',
            style: const TextStyle(
              fontSize: 15,
              fontWeight: FontWeight.w700,
              color: AppColors.primary,
            ),
          ),
          const SizedBox(height: 16),
          _buildResponsiveFields(fields, singleColumn: singleCol),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final double progressValue = _currentStep / _totalSteps;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Apertura de Cuenta Digital'),
        leading: IconButton(
          key: const Key('register_back_button'),
          icon: const Icon(Icons.arrow_back),
          onPressed: _returnToLogin,
        ),
      ),
      body: BlocBuilder<AuthBloc, AuthState>(
        builder: (BuildContext context, AuthState state) {
          final RegisteredClientResult? registered = state.registeredClient;
          if (registered != null) {
            return Center(
              child: SingleChildScrollView(
                padding: const EdgeInsets.all(24),
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 480),
                  child: Card(
                    child: Padding(
                      padding: const EdgeInsets.all(24),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        mainAxisSize: MainAxisSize.min,
                        children: <Widget>[
                          const Icon(
                            Icons.check_circle_outline,
                            color: AppColors.primary,
                            size: 48,
                          ),
                          const SizedBox(height: 12),
                          const Text(
                            '¡Registro completado exitosamente!',
                            textAlign: TextAlign.center,
                            style: TextStyle(
                              fontSize: 20,
                              fontWeight: FontWeight.w800,
                            ),
                          ),
                          const SizedBox(height: 12),
                          Text(
                            'Titular: ${registered.nombre} ${registered.apellidoPaterno}',
                            textAlign: TextAlign.center,
                          ),
                          Text(
                            'Usuario: ${registered.correo}',
                            textAlign: TextAlign.center,
                          ),
                          if (registered.numeroCuenta.isNotEmpty) ...<Widget>[
                            const SizedBox(height: 8),
                            Text(
                              'Cuenta asignada: ${registered.numeroCuenta}',
                              textAlign: TextAlign.center,
                              style: const TextStyle(
                                fontWeight: FontWeight.w700,
                                color: AppColors.primary,
                              ),
                            ),
                            Text(
                              'Saldo inicial: \$${registered.saldoInicial.toStringAsFixed(2)} MXN',
                              textAlign: TextAlign.center,
                            ),
                          ],
                          const SizedBox(height: 20),
                          ElevatedButton(
                            key: const Key('register_success_go_login_button'),
                            onPressed: _returnToLogin,
                            child: const Text('Ir a Iniciar Sesión'),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
            );
          }

          final String? activeError = _validationError ?? state.errorMessage;

          return SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 680),
                child: Card(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: <Widget>[
                        const Text(
                          'Apertura de Cuenta Digital',
                          style: TextStyle(
                            fontSize: 22,
                            fontWeight: FontWeight.w800,
                            color: AppColors.textPrimary,
                          ),
                        ),
                        const SizedBox(height: 6),
                        const Text(
                          'Complete su onboarding bancario para obtener su cuenta digital y acceso con 2FA.',
                          style: TextStyle(
                            fontSize: 13.5,
                            color: AppColors.textSecondary,
                          ),
                        ),
                        const SizedBox(height: 18),
                        ClipRRect(
                          borderRadius: BorderRadius.circular(999),
                          child: LinearProgressIndicator(
                            key: const Key('register_progress_bar'),
                            value: progressValue,
                            minHeight: 10,
                            backgroundColor: AppColors.borderSubtle,
                            valueColor: const AlwaysStoppedAnimation<Color>(
                              AppColors.primary,
                            ),
                          ),
                        ),
                        const SizedBox(height: 20),
                        if (activeError != null)
                          Container(
                            padding: const EdgeInsets.all(12),
                            margin: const EdgeInsets.only(bottom: 16),
                            decoration: BoxDecoration(
                              color: AppColors.dangerSoft,
                              borderRadius: BorderRadius.circular(8),
                              border: Border.all(color: AppColors.dangerBorder),
                            ),
                            child: Text(
                              activeError,
                              style: const TextStyle(
                                color: AppColors.danger,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ),
                        AnimatedSwitcher(
                          duration: const Duration(milliseconds: 280),
                          transitionBuilder: (
                            Widget child,
                            Animation<double> animation,
                          ) {
                            final Offset beginOffset = _slidingForward
                                ? const Offset(0.15, 0)
                                : const Offset(-0.15, 0);
                            return SlideTransition(
                              position: Tween<Offset>(
                                begin: beginOffset,
                                end: Offset.zero,
                              ).animate(
                                CurvedAnimation(
                                  parent: animation,
                                  curve: Curves.easeOutCubic,
                                ),
                              ),
                              child: FadeTransition(
                                opacity: animation,
                                child: child,
                              ),
                            );
                          },
                          child: _buildStepCard(state.loading),
                        ),
                        const SizedBox(height: 18),
                        Row(
                          mainAxisAlignment: MainAxisAlignment.end,
                          children: <Widget>[
                            if (_currentStep > 1) ...<Widget>[
                              OutlinedButton(
                                key: const Key('reg_prev_button'),
                                onPressed:
                                    state.loading ? null : _handlePreviousStep,
                                child: const Text('Anterior'),
                              ),
                              const SizedBox(width: 12),
                            ],
                            ElevatedButton(
                              key: _currentStep < _totalSteps
                                  ? const Key('reg_next_button')
                                  : const Key('reg_submit_button'),
                              onPressed:
                                  state.loading ? null : _handleNextOrSubmit,
                              child: Text(
                                _currentStep < _totalSteps
                                    ? 'Continuar'
                                    : (state.loading
                                        ? 'Registrando cuenta...'
                                        : 'Crear Cuenta Digital'),
                              ),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ),
          );
        },
      ),
    );
  }
}
