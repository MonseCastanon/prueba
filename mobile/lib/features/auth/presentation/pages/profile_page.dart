import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../../../../core/constants/app_colors.dart';
import '../../../../core/constants/onboarding_catalog_constants.dart';
import '../../../../core/di/injection_container.dart';
import '../../../../core/error/exceptions.dart';
import '../../../../core/validators/form_validators.dart';
import '../../data/datasources/auth_remote_data_source.dart';
import '../../data/models/client_profile_model.dart';
import '../../domain/entities/client_profile.dart';
import '../widgets/searchable_catalog_field.dart';

class ProfilePage extends StatefulWidget {
  const ProfilePage({
    super.key,
    this.onProfileLoaded,
  });

  final ValueChanged<ClientProfile>? onProfileLoaded;

  @override
  State<ProfilePage> createState() => _ProfilePageState();
}

class _ProfilePageState extends State<ProfilePage> {
  ClientProfile? _profile;
  bool _loading = true;
  bool _saving = false;
  String? _errorMessage;
  String? _validationError;
  String? _invalidFieldKey;
  String? _successMessage;

  final TextEditingController _correoCtrl = TextEditingController();
  final TextEditingController _telefonoMovilCtrl = TextEditingController();
  final TextEditingController _telefonoAltCtrl = TextEditingController();
  final TextEditingController _ocupacionCtrl = TextEditingController();
  final TextEditingController _empresaCtrl = TextEditingController();
  final TextEditingController _ingresoCtrl = TextEditingController();
  String _estadoCivil = 'SOLTERO';

  static const List<(String, String)> _estadoCivilOptions = <(String, String)>[
    ('SOLTERO', 'Soltero(a)'),
    ('CASADO', 'Casado(a)'),
    ('DIVORCIADO', 'Divorciado(a)'),
    ('VIUDO', 'Viudo(a)'),
    ('UNION_LIBRE', 'Unión libre'),
  ];

  @override
  void initState() {
    super.initState();
    _loadProfile();
  }

  @override
  void dispose() {
    _correoCtrl.dispose();
    _telefonoMovilCtrl.dispose();
    _telefonoAltCtrl.dispose();
    _ocupacionCtrl.dispose();
    _empresaCtrl.dispose();
    _ingresoCtrl.dispose();
    super.dispose();
  }

  void _populateControllers(ClientProfile profile) {
    _correoCtrl.text = profile.correo;
    _telefonoMovilCtrl.text = profile.telefonoMovil;
    _telefonoAltCtrl.text = profile.telefonoAlternativo ?? '';
    _ocupacionCtrl.text = profile.ocupacion;
    _empresaCtrl.text = profile.empresa;
    _ingresoCtrl.text = profile.ingresoMensual > 0
        ? profile.ingresoMensual.toStringAsFixed(2)
        : '';
    final String upperEstado = profile.estadoCivil.trim().toUpperCase();
    final bool validEstado =
        _estadoCivilOptions.any(((String, String) o) => o.$1 == upperEstado);
    _estadoCivil = validEstado ? upperEstado : 'SOLTERO';
  }

  Future<void> _loadProfile() async {
    setState(() {
      _loading = true;
      _errorMessage = null;
      _successMessage = null;
    });
    try {
      final ClientProfileModel? loaded =
          await sl<AuthRemoteDataSource>().fetchCurrentProfile();
      if (!mounted) {
        return;
      }
      if (loaded != null) {
        _populateControllers(loaded);
        widget.onProfileLoaded?.call(loaded);
      }
      setState(() {
        _profile = loaded;
        _loading = false;
      });
    } on AppException catch (e) {
      if (!mounted) {
        return;
      }
      setState(() {
        _loading = false;
        _errorMessage = e.message;
      });
    } catch (_) {
      if (!mounted) {
        return;
      }
      setState(() {
        _loading = false;
        _errorMessage = 'No fue posible consultar el perfil del titular.';
      });
    }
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

  (String, String)? _validateEditableFields() {
    final String? e1 = FormValidators.validateEmail(_correoCtrl.text);
    if (e1 != null) return (e1, 'profile_correo_field');

    final String? e2 = FormValidators.validatePhone10(_telefonoMovilCtrl.text);
    if (e2 != null) return (e2, 'profile_telefono_field');

    final String? e3 = FormValidators.validatePhone10(
      _telefonoAltCtrl.text,
      required: false,
    );
    if (e3 != null) return (e3, 'profile_telefono_alt_field');

    final String? e4 = FormValidators.validateGeneralText(
      _ocupacionCtrl.text,
      'La ocupación',
    );
    if (e4 != null) return (e4, 'profile_ocupacion_field');

    final String? e5 = FormValidators.validateGeneralText(
      _empresaCtrl.text,
      'La empresa',
    );
    if (e5 != null) return (e5, 'profile_empresa_field');

    final String? e6 = FormValidators.validatePositiveIncome(_ingresoCtrl.text);
    if (e6 != null) return (e6, 'profile_ingreso_field');

    return null;
  }

  Future<void> _saveProfile() async {
    final ClientProfile? current = _profile;
    if (current == null) {
      return;
    }
    final (String, String)? validationErr = _validateEditableFields();
    if (validationErr != null) {
      setState(() {
        _validationError = validationErr.$1;
        _invalidFieldKey = validationErr.$2;
        _successMessage = null;
      });
      return;
    }

    setState(() {
      _saving = true;
      _validationError = null;
      _invalidFieldKey = null;
      _errorMessage = null;
      _successMessage = null;
    });

    try {
      final ClientProfileUpdateInput input = ClientProfileUpdateInput(
        id: current.id,
        correo: _correoCtrl.text.trim().toLowerCase(),
        telefonoMovil: _telefonoMovilCtrl.text.trim(),
        telefonoAlternativo: _telefonoAltCtrl.text.trim().isEmpty
            ? null
            : _telefonoAltCtrl.text.trim(),
        estadoCivil: _estadoCivil,
        ocupacion: _ocupacionCtrl.text.trim(),
        empresa: _empresaCtrl.text.trim(),
        ingresoMensual: double.tryParse(_ingresoCtrl.text.trim()) ?? 0,
      );

      final ClientProfileModel updated = await sl<AuthRemoteDataSource>()
          .patchProfile(ClientProfilePatchRequestModel(input));
      if (!mounted) {
        return;
      }
      _populateControllers(updated);
      widget.onProfileLoaded?.call(updated);
      setState(() {
        _profile = updated;
        _saving = false;
        _successMessage = 'Perfil actualizado exitosamente.';
      });
    } on AppException catch (e) {
      if (!mounted) {
        return;
      }
      setState(() {
        _saving = false;
        _errorMessage = e.message;
      });
    } catch (_) {
      if (!mounted) {
        return;
      }
      setState(() {
        _saving = false;
        _errorMessage = 'No fue posible actualizar los datos del perfil.';
      });
    }
  }

  String _formatSexLabel(String? sexo) {
    final String s = (sexo ?? '').trim().toUpperCase();
    if (s == 'M') return 'Masculino (M)';
    if (s == 'F') return 'Femenino (F)';
    if (s == 'X') return 'No binario (X)';
    return s.isEmpty ? 'No especificado' : s;
  }

  Widget _buildReadOnlyItem({
    required String label,
    required String value,
    bool verifiedBadge = false,
  }) {
    return Container(
      padding: const EdgeInsets.all(12),
      margin: const EdgeInsets.only(bottom: 10),
      decoration: BoxDecoration(
        color: AppColors.surfaceSubtle,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: AppColors.borderSubtle),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: <Widget>[
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: <Widget>[
              Text(
                label.toUpperCase(),
                style: const TextStyle(
                  fontSize: 10.5,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 0.7,
                  color: AppColors.textSecondary,
                ),
              ),
              if (verifiedBadge)
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 2,
                  ),
                  decoration: BoxDecoration(
                    color: AppColors.primarySoft,
                    borderRadius: BorderRadius.circular(999),
                    border: Border.all(color: AppColors.primaryBorder),
                  ),
                  child: const Text(
                    'Verificado',
                    style: TextStyle(
                      fontSize: 10,
                      fontWeight: FontWeight.w700,
                      color: AppColors.primary,
                    ),
                  ),
                )
              else
                const Icon(
                  Icons.lock_outline,
                  size: 14,
                  color: AppColors.textSecondary,
                ),
            ],
          ),
          const SizedBox(height: 4),
          Text(
            value,
            style: const TextStyle(
              fontSize: 14,
              fontWeight: FontWeight.w700,
              color: AppColors.textPrimary,
            ),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_loading && _profile == null) {
      return const _ProfileSkeletonView();
    }

    final ClientProfile? profile = _profile;
    final ClientAccountSummary? activeAccount = profile?.activeAccount;

    return RefreshIndicator(
      onRefresh: _loadProfile,
      child: SingleChildScrollView(
        physics: const AlwaysScrollableScrollPhysics(),
        padding: const EdgeInsets.all(16),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 720),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: <Widget>[
                const Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: <Widget>[
                    Text(
                      'EXPEDIENTE DEL TITULAR',
                      style: TextStyle(
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                        letterSpacing: 1.2,
                        color: AppColors.primary,
                      ),
                    ),
                    SizedBox(height: 2),
                    Text(
                      'Mi Perfil',
                      style: TextStyle(
                        fontSize: 22,
                        fontWeight: FontWeight.w800,
                        color: AppColors.textPrimary,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                if (_errorMessage != null)
                  Container(
                    padding: const EdgeInsets.all(12),
                    margin: const EdgeInsets.only(bottom: 12),
                    decoration: BoxDecoration(
                      color: AppColors.dangerSoft,
                      borderRadius: BorderRadius.circular(8),
                      border: Border.all(color: AppColors.dangerBorder),
                    ),
                    child: Text(
                      _errorMessage!,
                      style: const TextStyle(
                        color: AppColors.danger,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                if (_successMessage != null)
                  Container(
                    padding: const EdgeInsets.all(12),
                    margin: const EdgeInsets.only(bottom: 12),
                    decoration: BoxDecoration(
                      color: AppColors.primarySoft,
                      borderRadius: BorderRadius.circular(8),
                      border: Border.all(color: AppColors.primaryBorder),
                    ),
                    child: Row(
                      children: <Widget>[
                        const Icon(
                          Icons.check_circle_outline,
                          color: AppColors.primary,
                          size: 20,
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: Text(
                            _successMessage!,
                            style: const TextStyle(
                              color: AppColors.primary,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                if (profile != null) ...<Widget>[
                  Card(
                    clipBehavior: Clip.antiAlias,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: <Widget>[
                        Container(
                          color: AppColors.navyDark,
                          padding: const EdgeInsets.symmetric(
                            horizontal: 18,
                            vertical: 14,
                          ),
                          child: const Text(
                            'Identidad Oficial y Cuenta Bancaria',
                            style: TextStyle(
                              fontSize: 16,
                              fontWeight: FontWeight.w800,
                              color: Colors.white,
                            ),
                          ),
                        ),
                        Padding(
                          padding: const EdgeInsets.all(18),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: <Widget>[
                              Container(
                                padding: const EdgeInsets.all(16),
                                decoration: BoxDecoration(
                                  color: AppColors.primarySoft,
                                  borderRadius: BorderRadius.circular(10),
                                  border: Border.all(
                                    color: AppColors.primaryBorder,
                                  ),
                                ),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: <Widget>[
                                    Row(
                                      mainAxisAlignment:
                                          MainAxisAlignment.spaceBetween,
                                      children: <Widget>[
                                        const Row(
                                          children: <Widget>[
                                            Icon(
                                              Icons.account_balance_outlined,
                                              color: AppColors.primary,
                                              size: 20,
                                            ),
                                            SizedBox(width: 8),
                                            Text(
                                              'CUENTA BANCARIA ACTIVA',
                                              style: TextStyle(
                                                fontSize: 11,
                                                fontWeight: FontWeight.w700,
                                                letterSpacing: 0.8,
                                                color: AppColors.primary,
                                              ),
                                            ),
                                          ],
                                        ),
                                        if (activeAccount != null)
                                          Container(
                                            padding: const EdgeInsets.symmetric(
                                              horizontal: 8,
                                              vertical: 3,
                                            ),
                                            decoration: BoxDecoration(
                                              color: AppColors.primary,
                                              borderRadius:
                                                  BorderRadius.circular(999),
                                            ),
                                            child: Text(
                                              activeAccount.estatus,
                                              style: const TextStyle(
                                                fontSize: 10,
                                                fontWeight: FontWeight.w700,
                                                color: Colors.white,
                                              ),
                                            ),
                                          ),
                                      ],
                                    ),
                                    const SizedBox(height: 8),
                                    Text(
                                      activeAccount != null
                                          ? activeAccount.numeroCuenta
                                          : 'Sin cuenta asignada',
                                      style: const TextStyle(
                                        fontSize: 17,
                                        fontWeight: FontWeight.w800,
                                        color: AppColors.textPrimary,
                                      ),
                                    ),
                                    const SizedBox(height: 10),
                                    const Text(
                                      'Saldo actual disponible',
                                      style: TextStyle(
                                        fontSize: 12,
                                        color: AppColors.textSecondary,
                                      ),
                                    ),
                                    Text(
                                      activeAccount != null
                                          ? '\$${activeAccount.saldo.toStringAsFixed(2)} MXN'
                                          : '\$0.00 MXN',
                                      style: const TextStyle(
                                        fontSize: 22,
                                        fontWeight: FontWeight.w800,
                                        color: AppColors.primary,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(height: 12),
                              Container(
                                padding: const EdgeInsets.all(12),
                                decoration: BoxDecoration(
                                  color: AppColors.surfaceSubtle,
                                  borderRadius: BorderRadius.circular(8),
                                  border: Border.all(
                                    color: AppColors.borderSubtle,
                                  ),
                                ),
                                child: const Row(
                                  children: <Widget>[
                                    Icon(
                                      Icons.lock_outline,
                                      size: 18,
                                      color: AppColors.primary,
                                    ),
                                    SizedBox(width: 8),
                                    Expanded(
                                      child: Text(
                                        'Datos oficiales protegidos por normativa bancaria (solo lectura). La CURP y el RFC son inmutables.',
                                        style: TextStyle(
                                          fontSize: 12.5,
                                          color: AppColors.textSecondary,
                                        ),
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(height: 12),
                              _buildReadOnlyItem(
                                label: 'Nombre completo del titular',
                                value: profile.fullName,
                              ),
                              _buildReadOnlyItem(
                                label: 'CURP',
                                value: profile.curp,
                                verifiedBadge: true,
                              ),
                              _buildReadOnlyItem(
                                label: 'RFC',
                                value: profile.rfc,
                                verifiedBadge: true,
                              ),
                              _buildReadOnlyItem(
                                label: 'Fecha de nacimiento',
                                value: profile.fechaNacimiento ?? 'No disponible',
                              ),
                              _buildReadOnlyItem(
                                label: 'Sexo',
                                value: _formatSexLabel(profile.sexo),
                              ),
                              _buildReadOnlyItem(
                                label: 'Nacionalidad',
                                value: profile.nacionalidad,
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 16),
                  Card(
                    clipBehavior: Clip.antiAlias,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: <Widget>[
                        Container(
                          color: AppColors.primary,
                          padding: const EdgeInsets.symmetric(
                            horizontal: 18,
                            vertical: 14,
                          ),
                          child: const Text(
                            'Contacto y Datos Laborales (Editable)',
                            style: TextStyle(
                              fontSize: 16,
                              fontWeight: FontWeight.w800,
                              color: Colors.white,
                            ),
                          ),
                        ),
                        Padding(
                          padding: const EdgeInsets.all(18),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: <Widget>[
                              if (_validationError != null)
                                Container(
                                  padding: const EdgeInsets.all(12),
                                  margin: const EdgeInsets.only(bottom: 14),
                                  decoration: BoxDecoration(
                                    color: AppColors.dangerSoft,
                                    borderRadius: BorderRadius.circular(8),
                                    border: Border.all(
                                      color: AppColors.dangerBorder,
                                    ),
                                  ),
                                  child: Text(
                                    _validationError!,
                                    style: const TextStyle(
                                      color: AppColors.danger,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                                ),
                              TextFormField(
                                key: const Key('profile_correo_field'),
                                controller: _correoCtrl,
                                keyboardType: TextInputType.emailAddress,
                                enabled: !_saving,
                                onChanged: (_) =>
                                    _clearFieldError('profile_correo_field'),
                                decoration: InputDecoration(
                                  labelText: 'Correo electrónico *',
                                  errorText:
                                      _fieldErrorFor('profile_correo_field'),
                                ),
                              ),
                              const SizedBox(height: 12),
                              DropdownButtonFormField<String>(
                                key: const Key('profile_estado_civil_dropdown'),
                                initialValue: _estadoCivil,
                                decoration: const InputDecoration(
                                  labelText: 'Estado civil *',
                                ),
                                items: _estadoCivilOptions
                                    .map(
                                      ((String, String) opt) =>
                                          DropdownMenuItem<String>(
                                        value: opt.$1,
                                        child: Text(opt.$2),
                                      ),
                                    )
                                    .toList(),
                                onChanged: _saving
                                    ? null
                                    : (String? val) {
                                        if (val != null) {
                                          setState(() => _estadoCivil = val);
                                        }
                                      },
                              ),
                              const SizedBox(height: 12),
                              TextFormField(
                                key: const Key('profile_telefono_field'),
                                controller: _telefonoMovilCtrl,
                                keyboardType: TextInputType.number,
                                inputFormatters: <TextInputFormatter>[
                                  FilteringTextInputFormatter.digitsOnly,
                                  LengthLimitingTextInputFormatter(10),
                                ],
                                enabled: !_saving,
                                onChanged: (_) =>
                                    _clearFieldError('profile_telefono_field'),
                                decoration: InputDecoration(
                                  labelText: 'Teléfono móvil (10 dígitos) *',
                                  errorText:
                                      _fieldErrorFor('profile_telefono_field'),
                                ),
                              ),
                              const SizedBox(height: 12),
                              TextFormField(
                                key: const Key('profile_telefono_alt_field'),
                                controller: _telefonoAltCtrl,
                                keyboardType: TextInputType.number,
                                inputFormatters: <TextInputFormatter>[
                                  FilteringTextInputFormatter.digitsOnly,
                                  LengthLimitingTextInputFormatter(10),
                                ],
                                enabled: !_saving,
                                onChanged: (_) => _clearFieldError(
                                  'profile_telefono_alt_field',
                                ),
                                decoration: InputDecoration(
                                  labelText:
                                      'Teléfono alternativo (opcional, 10 dígitos)',
                                  errorText: _fieldErrorFor(
                                    'profile_telefono_alt_field',
                                  ),
                                ),
                              ),
                              const SizedBox(height: 12),
                              SearchableCatalogField(
                                fieldKey: const Key('profile_ocupacion_field'),
                                controller: _ocupacionCtrl,
                                labelText: 'Ocupación / Profesión *',
                                options:
                                    OnboardingCatalogConstants.ocupacionesSinco,
                                strictCatalog: true,
                                enabled: !_saving,
                                errorText:
                                    _fieldErrorFor('profile_ocupacion_field'),
                                onChanged: (_) =>
                                    _clearFieldError('profile_ocupacion_field'),
                              ),
                              const SizedBox(height: 12),
                              TextFormField(
                                key: const Key('profile_empresa_field'),
                                controller: _empresaCtrl,
                                enabled: !_saving,
                                onChanged: (_) =>
                                    _clearFieldError('profile_empresa_field'),
                                decoration: InputDecoration(
                                  labelText: 'Empresa *',
                                  errorText:
                                      _fieldErrorFor('profile_empresa_field'),
                                ),
                              ),
                              const SizedBox(height: 12),
                              TextFormField(
                                key: const Key('profile_ingreso_field'),
                                controller: _ingresoCtrl,
                                keyboardType:
                                    const TextInputType.numberWithOptions(
                                  decimal: true,
                                ),
                                inputFormatters: <TextInputFormatter>[
                                  FilteringTextInputFormatter.allow(
                                    RegExp(r'[0-9.]'),
                                  ),
                                ],
                                enabled: !_saving,
                                onChanged: (_) =>
                                    _clearFieldError('profile_ingreso_field'),
                                decoration: InputDecoration(
                                  labelText: 'Ingreso mensual (MXN) *',
                                  errorText:
                                      _fieldErrorFor('profile_ingreso_field'),
                                ),
                              ),
                              const SizedBox(height: 18),
                              ElevatedButton(
                                key: const Key('profile_save_button'),
                                onPressed: _saving ? null : _saveProfile,
                                child: Text(
                                  _saving
                                      ? 'Guardando cambios...'
                                      : 'Guardar cambios',
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _ProfileSkeletonView extends StatelessWidget {
  const _ProfileSkeletonView();

  Widget _skeletonBox({
    required double height,
    double? width,
    double radius = 8,
  }) {
    return Container(
      width: width,
      height: height,
      decoration: BoxDecoration(
        color: AppColors.borderSubtle,
        borderRadius: BorderRadius.circular(radius),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      key: const Key('profile_skeleton_view'),
      padding: const EdgeInsets.all(16),
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 720),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: <Widget>[
              _skeletonBox(width: 140, height: 12, radius: 4),
              const SizedBox(height: 6),
              _skeletonBox(width: 110, height: 22, radius: 4),
              const SizedBox(height: 14),
              Card(
                clipBehavior: Clip.antiAlias,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: <Widget>[
                    Container(
                      color: AppColors.navyDark,
                      padding: const EdgeInsets.symmetric(
                        horizontal: 18,
                        vertical: 14,
                      ),
                      child: _skeletonBox(width: 220, height: 16, radius: 4),
                    ),
                    Padding(
                      padding: const EdgeInsets.all(18),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: <Widget>[
                          _skeletonBox(height: 96, radius: 10),
                          const SizedBox(height: 12),
                          for (int i = 0; i < 4; i++) ...<Widget>[
                            _skeletonBox(height: 54, radius: 10),
                            const SizedBox(height: 10),
                          ],
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 16),
              Card(
                clipBehavior: Clip.antiAlias,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: <Widget>[
                    Container(
                      color: AppColors.primary,
                      padding: const EdgeInsets.symmetric(
                        horizontal: 18,
                        vertical: 14,
                      ),
                      child: _skeletonBox(width: 200, height: 16, radius: 4),
                    ),
                    Padding(
                      padding: const EdgeInsets.all(18),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: <Widget>[
                          for (int i = 0; i < 5; i++) ...<Widget>[
                            _skeletonBox(height: 48, radius: 8),
                            const SizedBox(height: 12),
                          ],
                          _skeletonBox(height: 46, radius: 8),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
