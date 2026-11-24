import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import '../../../../core/validators/form_validators.dart';
import '../../domain/entities/registration_data.dart';
import '../bloc/auth_bloc.dart';
import '../bloc/auth_event.dart';
import '../bloc/auth_state.dart';

class RegisterPage extends StatefulWidget {
  const RegisterPage({super.key});

  @override
  State<RegisterPage> createState() => _RegisterPageState();
}

class _RegisterPageState extends State<RegisterPage> {
  final GlobalKey<FormState> _formKey = GlobalKey<FormState>();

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
  void dispose() {
    _nombreCtrl.dispose();
    _segundoNombreCtrl.dispose();
    _apellidoPaternoCtrl.dispose();
    _apellidoMaternoCtrl.dispose();
    _fechaNacimientoCtrl.dispose();
    _curpCtrl.dispose();
    _rfcCtrl.dispose();
    _correoCtrl.dispose();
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

  void _submitRegistration() {
    if (!(_formKey.currentState?.validate() ?? false)) {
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

  @override
  Widget build(BuildContext context) {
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
                            Icons.check_circle,
                            color: Colors.green,
                            size: 48,
                          ),
                          const SizedBox(height: 12),
                          const Text(
                            '¡Registro completado exitosamente!',
                            textAlign: TextAlign.center,
                            style: TextStyle(
                              fontSize: 20,
                              fontWeight: FontWeight.bold,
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
                              style: const TextStyle(fontWeight: FontWeight.bold),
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

          return SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 540),
                child: Form(
                  key: _formKey,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: <Widget>[
                      const Text(
                        'Onboarding Bancario',
                        style: TextStyle(
                          fontSize: 20,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                      const SizedBox(height: 6),
                      const Text(
                        'Complete sus datos oficiales para generar su cuenta digital y credenciales.',
                      ),
                      const SizedBox(height: 16),
                      if (state.errorMessage != null)
                        Container(
                          padding: const EdgeInsets.all(12),
                          margin: const EdgeInsets.only(bottom: 16),
                          color: Colors.red.shade50,
                          child: Text(
                            state.errorMessage!,
                            style: TextStyle(color: Colors.red.shade800),
                          ),
                        ),
                      const Text(
                        '1. Datos Personales',
                        style: TextStyle(
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                      const SizedBox(height: 8),
                      TextFormField(
                        key: const Key('reg_nombre_field'),
                        controller: _nombreCtrl,
                        decoration: const InputDecoration(labelText: 'Nombre *'),
                        validator: (String? v) => FormValidators.validatePersonName(
                          v,
                          fieldLabel: 'El nombre',
                        ),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_segundo_nombre_field'),
                        controller: _segundoNombreCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Segundo nombre (opcional)',
                        ),
                        validator: (String? v) => FormValidators.validatePersonName(
                          v,
                          fieldLabel: 'El segundo nombre',
                          required: false,
                        ),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_apellido_paterno_field'),
                        controller: _apellidoPaternoCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Apellido paterno *',
                        ),
                        validator: (String? v) => FormValidators.validatePersonName(
                          v,
                          fieldLabel: 'El apellido paterno',
                        ),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_apellido_materno_field'),
                        controller: _apellidoMaternoCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Apellido materno *',
                        ),
                        validator: (String? v) => FormValidators.validatePersonName(
                          v,
                          fieldLabel: 'El apellido materno',
                        ),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_fecha_nacimiento_field'),
                        controller: _fechaNacimientoCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Fecha de nacimiento (AAAA-MM-DD) *',
                          hintText: '1995-08-15',
                        ),
                        validator: FormValidators.validateAdultBirthDate,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      DropdownButtonFormField<String>(
                        key: const Key('reg_sexo_dropdown'),
                        initialValue: _sexo,
                        decoration: const InputDecoration(labelText: 'Sexo *'),
                        items: const <DropdownMenuItem<String>>[
                          DropdownMenuItem<String>(
                            value: 'M',
                            child: Text('Masculino (M)'),
                          ),
                          DropdownMenuItem<String>(
                            value: 'F',
                            child: Text('Femenino (F)'),
                          ),
                          DropdownMenuItem<String>(
                            value: 'X',
                            child: Text('No binario (X)'),
                          ),
                        ],
                        onChanged: state.loading
                            ? null
                            : (String? val) {
                                if (val != null) {
                                  setState(() => _sexo = val);
                                }
                              },
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_curp_field'),
                        controller: _curpCtrl,
                        textCapitalization: TextCapitalization.characters,
                        decoration: const InputDecoration(
                          labelText: 'CURP (18 caracteres) *',
                        ),
                        validator: FormValidators.validateCurp,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_rfc_field'),
                        controller: _rfcCtrl,
                        textCapitalization: TextCapitalization.characters,
                        decoration: const InputDecoration(
                          labelText: 'RFC (13 caracteres) *',
                        ),
                        validator: FormValidators.validateRfc,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      DropdownButtonFormField<String>(
                        key: const Key('reg_estado_civil_dropdown'),
                        initialValue: _estadoCivil,
                        decoration: const InputDecoration(
                          labelText: 'Estado civil *',
                        ),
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
                          DropdownMenuItem<String>(
                            value: 'VIUDO',
                            child: Text('Viudo(a)'),
                          ),
                          DropdownMenuItem<String>(
                            value: 'UNION_LIBRE',
                            child: Text('Unión libre'),
                          ),
                        ],
                        onChanged: state.loading
                            ? null
                            : (String? val) {
                                if (val != null) {
                                  setState(() => _estadoCivil = val);
                                }
                              },
                      ),
                      const SizedBox(height: 20),
                      const Text(
                        '2. Contacto y Datos Laborales',
                        style: TextStyle(
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                      const SizedBox(height: 8),
                      TextFormField(
                        key: const Key('reg_correo_field'),
                        controller: _correoCtrl,
                        keyboardType: TextInputType.emailAddress,
                        decoration: const InputDecoration(
                          labelText: 'Correo electrónico *',
                        ),
                        validator: FormValidators.validateEmail,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_telefono_field'),
                        controller: _telefonoCtrl,
                        keyboardType: TextInputType.phone,
                        decoration: const InputDecoration(
                          labelText: 'Teléfono móvil (10 dígitos) *',
                        ),
                        validator: FormValidators.validatePhone10,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_telefono_alt_field'),
                        controller: _telefonoAltCtrl,
                        keyboardType: TextInputType.phone,
                        decoration: const InputDecoration(
                          labelText: 'Teléfono alternativo (opcional)',
                        ),
                        validator: (String? v) =>
                            FormValidators.validatePhone10(v, required: false),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_ocupacion_field'),
                        controller: _ocupacionCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Ocupación *',
                        ),
                        validator: (String? v) =>
                            FormValidators.validateGeneralText(v, 'La ocupación'),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_empresa_field'),
                        controller: _empresaCtrl,
                        decoration: const InputDecoration(labelText: 'Empresa *'),
                        validator: (String? v) =>
                            FormValidators.validateGeneralText(v, 'La empresa'),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_ingreso_field'),
                        controller: _ingresoCtrl,
                        keyboardType: const TextInputType.numberWithOptions(
                          decimal: true,
                        ),
                        decoration: const InputDecoration(
                          labelText: 'Ingreso mensual (MXN) *',
                        ),
                        validator: FormValidators.validatePositiveIncome,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 20),
                      const Text(
                        '3. Domicilio',
                        style: TextStyle(
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                      const SizedBox(height: 8),
                      TextFormField(
                        key: const Key('reg_calle_field'),
                        controller: _calleCtrl,
                        decoration: const InputDecoration(labelText: 'Calle *'),
                        validator: FormValidators.validateStreet,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_num_ext_field'),
                        controller: _numExteriorCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Número exterior *',
                        ),
                        validator: FormValidators.validateExtIntNumber,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_num_int_field'),
                        controller: _numInteriorCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Número interior (opcional)',
                        ),
                        validator: (String? v) =>
                            FormValidators.validateExtIntNumber(v, required: false),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_colonia_field'),
                        controller: _coloniaCtrl,
                        decoration: const InputDecoration(labelText: 'Colonia *'),
                        validator: (String? v) =>
                            FormValidators.validateGeneralText(v, 'La colonia'),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_municipio_field'),
                        controller: _municipioCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Municipio o Alcaldía *',
                        ),
                        validator: (String? v) =>
                            FormValidators.validateGeneralText(v, 'El municipio'),
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_estado_field'),
                        controller: _estadoCtrl,
                        decoration: const InputDecoration(labelText: 'Estado *'),
                        validator: FormValidators.validateStateName,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_cp_field'),
                        controller: _cpCtrl,
                        keyboardType: TextInputType.number,
                        decoration: const InputDecoration(
                          labelText: 'Código postal (5 dígitos) *',
                        ),
                        validator: FormValidators.validatePostalCode,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 20),
                      const Text(
                        '4. Credenciales y PIN Transaccional',
                        style: TextStyle(
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                      const SizedBox(height: 8),
                      TextFormField(
                        key: const Key('reg_password_field'),
                        controller: _passwordCtrl,
                        obscureText: true,
                        decoration: const InputDecoration(
                          labelText: 'Contraseña *',
                        ),
                        validator: FormValidators.validateStrongPassword,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_confirm_password_field'),
                        controller: _confirmPasswordCtrl,
                        obscureText: true,
                        decoration: const InputDecoration(
                          labelText: 'Confirmar contraseña *',
                        ),
                        validator: (String? val) {
                          if ((val ?? '') != _passwordCtrl.text) {
                            return 'La confirmación de contraseña no coincide.';
                          }
                          return null;
                        },
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        key: const Key('reg_pin_field'),
                        controller: _pinCtrl,
                        obscureText: true,
                        keyboardType: TextInputType.number,
                        decoration: const InputDecoration(
                          labelText: 'PIN transaccional (4 a 6 dígitos) *',
                        ),
                        validator: FormValidators.validatePin,
                        enabled: !state.loading,
                      ),
                      const SizedBox(height: 24),
                      ElevatedButton(
                        key: const Key('reg_submit_button'),
                        onPressed: state.loading ? null : _submitRegistration,
                        child: Text(
                          state.loading
                              ? 'Registrando cuenta...'
                              : 'Crear Cuenta Digital',
                        ),
                      ),
                    ],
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
