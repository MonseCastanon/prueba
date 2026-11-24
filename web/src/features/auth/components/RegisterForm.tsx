import { useState, type FormEvent } from 'react'
import type {
  ClienteRegistroPayload,
  EstadoCivil,
  Sexo,
} from '../types/authTypes'

interface RegisterFormProps {
  readonly loading: boolean
  readonly onSubmit: (payload: ClienteRegistroPayload) => Promise<boolean>
}

interface WizardStepMeta {
  readonly step: number
  readonly title: string
  readonly subtitle: string
  readonly percent: number
}

const WIZARD_STEPS: readonly WizardStepMeta[] = [
  {
    step: 1,
    title: 'Datos Personales',
    subtitle: 'Identificación oficial del titular',
    percent: 25,
  },
  {
    step: 2,
    title: 'Contacto y Laboral',
    subtitle: 'Medios de contacto e información económica',
    percent: 50,
  },
  {
    step: 3,
    title: 'Domicilio',
    subtitle: 'Dirección de residencia actual',
    percent: 75,
  },
  {
    step: 4,
    title: 'Seguridad y PIN',
    subtitle: 'Credenciales de acceso y firma transaccional',
    percent: 100,
  },
]

const NAME_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ]+( [a-zA-ZáéíóúÁÉÍÓÚñÑ]+)*$/
const CURP_PATTERN = /^[A-Z]{4}[0-9]{6}[HM][A-Z]{5}[A-Z0-9]{2}$/
const RFC_PATTERN = /^[A-ZÑ&]{4}[0-9]{6}[A-Z0-9]{3}$/
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const PHONE_PATTERN = /^[0-9]{10}$/
const TEXT_FIELD_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,-]+$/
const STREET_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,#-]+$/
const EXT_INT_PATTERN = /^[a-zA-Z0-9 -]+$/
const STATE_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ ]+$/
const CP_PATTERN = /^[0-9]{5}$/
const PASSWORD_PATTERN =
  /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&._-])[A-Za-z\d@$!%*?&._-]{8,64}$/
const PIN_PATTERN = /^\d{4,6}$/

function isAdultDate(isoDate: string): boolean {
  if (!isoDate) {
    return false
  }
  const birth = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(birth.getTime())) {
    return false
  }
  const today = new Date()
  let age = today.getFullYear() - birth.getFullYear()
  const monthDiff = today.getMonth() - birth.getMonth()
  if (monthDiff < 0 || (monthDiff === 0 && today.getDate() < birth.getDate())) {
    age -= 1
  }
  return age >= 18
}

export function RegisterForm({ loading, onSubmit }: RegisterFormProps) {
  const [currentStep, setCurrentStep] = useState(1)
  const [slideDirection, setSlideDirection] = useState<'next' | 'prev'>('next')

  // Paso 1: Datos Personales
  const [nombre, setNombre] = useState('')
  const [segundoNombre, setSegundoNombre] = useState('')
  const [apellidoPaterno, setApellidoPaterno] = useState('')
  const [apellidoMaterno, setApellidoMaterno] = useState('')
  const [fechaNacimiento, setFechaNacimiento] = useState('')
  const [curp, setCurp] = useState('')
  const [rfc, setRfc] = useState('')
  const [sexo, setSexo] = useState<Sexo>('M')
  const [estadoCivil, setEstadoCivil] = useState<EstadoCivil>('SOLTERO')

  // Paso 2: Contacto y Laboral
  const [correo, setCorreo] = useState('')
  const [telefonoMovil, setTelefonoMovil] = useState('')
  const [telefonoAlternativo, setTelefonoAlternativo] = useState('')
  const [ocupacion, setOcupacion] = useState('')
  const [empresa, setEmpresa] = useState('')
  const [ingresoMensual, setIngresoMensual] = useState('')

  // Paso 3: Domicilio
  const [calle, setCalle] = useState('')
  const [numeroExterior, setNumeroExterior] = useState('')
  const [numeroInterior, setNumeroInterior] = useState('')
  const [colonia, setColonia] = useState('')
  const [municipio, setMunicipio] = useState('')
  const [estado, setEstado] = useState('')
  const [codigoPostal, setCodigoPostal] = useState('')

  // Paso 4: Seguridad
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [pin, setPin] = useState('')
  const [validationError, setValidationError] = useState<string | null>(null)

  const validateStep1 = (): string | null => {
    const cleanNombre = nombre.trim()
    if (cleanNombre.length < 2 || !NAME_PATTERN.test(cleanNombre)) {
      return 'El nombre es obligatorio y solo debe contener letras.'
    }
    const cleanSegundo = segundoNombre.trim()
    if (cleanSegundo !== '' && !NAME_PATTERN.test(cleanSegundo)) {
      return 'El segundo nombre solo debe contener letras.'
    }
    const cleanPaterno = apellidoPaterno.trim()
    if (cleanPaterno.length < 2 || !NAME_PATTERN.test(cleanPaterno)) {
      return 'El apellido paterno es obligatorio y solo debe contener letras.'
    }
    const cleanMaterno = apellidoMaterno.trim()
    if (cleanMaterno.length < 2 || !NAME_PATTERN.test(cleanMaterno)) {
      return 'El apellido materno es obligatorio y solo debe contener letras.'
    }
    if (!isAdultDate(fechaNacimiento)) {
      return 'El solicitante debe ser mayor de 18 años.'
    }
    const cleanCurp = curp.trim().toUpperCase()
    if (!CURP_PATTERN.test(cleanCurp)) {
      return 'Formato de CURP oficial inválido (18 caracteres alfanuméricos).'
    }
    const cleanRfc = rfc.trim().toUpperCase()
    if (!RFC_PATTERN.test(cleanRfc)) {
      return 'Formato de RFC de persona física inválido (13 caracteres).'
    }
    return null
  }

  const validateStep2 = (): string | null => {
    const cleanCorreo = correo.trim().toLowerCase()
    if (!EMAIL_PATTERN.test(cleanCorreo)) {
      return 'Ingrese un correo electrónico válido.'
    }
    const cleanTel = telefonoMovil.trim()
    if (!PHONE_PATTERN.test(cleanTel)) {
      return 'El teléfono móvil debe contener exactamente 10 dígitos numéricos.'
    }
    const cleanTelAlt = telefonoAlternativo.trim()
    if (cleanTelAlt !== '' && !PHONE_PATTERN.test(cleanTelAlt)) {
      return 'El teléfono alternativo debe contener exactamente 10 dígitos numéricos.'
    }
    const cleanOcupacion = ocupacion.trim()
    if (!cleanOcupacion || !TEXT_FIELD_PATTERN.test(cleanOcupacion)) {
      return 'La ocupación es obligatoria y sin caracteres especiales.'
    }
    const cleanEmpresa = empresa.trim()
    if (!cleanEmpresa || !TEXT_FIELD_PATTERN.test(cleanEmpresa)) {
      return 'La empresa es obligatoria y sin caracteres especiales.'
    }
    const ingresoNum = Number(ingresoMensual)
    if (Number.isNaN(ingresoNum) || ingresoNum <= 0) {
      return 'El ingreso mensual debe ser mayor a cero.'
    }
    return null
  }

  const validateStep3 = (): string | null => {
    const cleanCalle = calle.trim()
    if (!cleanCalle || !STREET_PATTERN.test(cleanCalle)) {
      return 'La calle del domicilio es obligatoria.'
    }
    const cleanNumExt = numeroExterior.trim()
    if (!cleanNumExt || !EXT_INT_PATTERN.test(cleanNumExt)) {
      return 'El número exterior es obligatorio.'
    }
    const cleanNumInt = numeroInterior.trim()
    if (cleanNumInt !== '' && !EXT_INT_PATTERN.test(cleanNumInt)) {
      return 'El número interior contiene caracteres inválidos.'
    }
    const cleanColonia = colonia.trim()
    if (!cleanColonia || !TEXT_FIELD_PATTERN.test(cleanColonia)) {
      return 'La colonia es obligatoria.'
    }
    const cleanMunicipio = municipio.trim()
    if (!cleanMunicipio || !TEXT_FIELD_PATTERN.test(cleanMunicipio)) {
      return 'El municipio o alcaldía es obligatorio.'
    }
    const cleanEstado = estado.trim()
    if (!cleanEstado || !STATE_PATTERN.test(cleanEstado)) {
      return 'El estado es obligatorio y solo debe contener letras.'
    }
    const cleanCp = codigoPostal.trim()
    if (!CP_PATTERN.test(cleanCp)) {
      return 'El código postal debe contener exactamente 5 dígitos numéricos.'
    }
    return null
  }

  const validateStep4 = (): string | null => {
    if (!PASSWORD_PATTERN.test(password)) {
      return 'La contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula, un número y un carácter especial.'
    }
    if (password !== confirmPassword) {
      return 'La confirmación de contraseña no coincide.'
    }
    const cleanPin = pin.trim()
    if (!PIN_PATTERN.test(cleanPin)) {
      return 'El PIN transaccional debe contener entre 4 y 6 dígitos numéricos.'
    }
    return null
  }

  const validateCurrentStep = (step: number): string | null => {
    if (step === 1) return validateStep1()
    if (step === 2) return validateStep2()
    if (step === 3) return validateStep3()
    return validateStep4()
  }

  const handlePreviousStep = () => {
    setValidationError(null)
    setSlideDirection('prev')
    setCurrentStep((prev) => Math.max(1, prev - 1))
  }

  const handleFormSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const stepError = validateCurrentStep(currentStep)
    if (stepError) {
      setValidationError(stepError)
      return
    }
    setValidationError(null)

    if (currentStep < WIZARD_STEPS.length) {
      setSlideDirection('next')
      setCurrentStep((prev) => prev + 1)
      return
    }

    const cleanSegundo = segundoNombre.trim()
    const cleanTelAlt = telefonoAlternativo.trim()
    const cleanNumInt = numeroInterior.trim()

    const payload: ClienteRegistroPayload = {
      nombre: nombre.trim(),
      ...(cleanSegundo !== '' ? { segundoNombre: cleanSegundo } : {}),
      apellidoPaterno: apellidoPaterno.trim(),
      apellidoMaterno: apellidoMaterno.trim(),
      fechaNacimiento,
      curp: curp.trim().toUpperCase(),
      rfc: rfc.trim().toUpperCase(),
      sexo,
      nacionalidad: 'MEX',
      estadoCivil,
      correo: correo.trim().toLowerCase(),
      telefonoMovil: telefonoMovil.trim(),
      ...(cleanTelAlt !== '' ? { telefonoAlternativo: cleanTelAlt } : {}),
      ocupacion: ocupacion.trim(),
      empresa: empresa.trim(),
      ingresoMensual: Number(ingresoMensual),
      domicilio: {
        calle: calle.trim(),
        numeroExterior: numeroExterior.trim(),
        ...(cleanNumInt !== '' ? { numeroInterior: cleanNumInt } : {}),
        colonia: colonia.trim(),
        municipio: municipio.trim(),
        estado: estado.trim(),
        codigoPostal: codigoPostal.trim(),
        pais: 'MEX',
      },
      password,
      pin: pin.trim(),
    }

    await onSubmit(payload)
  }

  const activeMeta = WIZARD_STEPS[currentStep - 1]
  const slideAnimClass =
    slideDirection === 'next' ? 'wizard-slide-next' : 'wizard-slide-prev'

  return (
    <form onSubmit={(e) => void handleFormSubmit(e)} noValidate className="auth-form">
      <div
        className="wizard-progress-track"
        role="progressbar"
        aria-valuenow={activeMeta.percent}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label="Progreso del registro"
      >
        <div
          className="wizard-progress-fill"
          style={{ width: `${activeMeta.percent}%` }}
        />
      </div>

      {validationError && (
        <div role="alert" className="form-validation-error">
          {validationError}
        </div>
      )}

      <div className="wizard-slider-viewport">
        {currentStep === 1 && (
          <fieldset
            key="step-1"
            className={`register-fieldset wizard-slide-card ${slideAnimClass}`}
            disabled={loading}
          >
            <legend className="register-legend">
              1. {activeMeta.title} — {activeMeta.subtitle}
            </legend>
            <div className="register-grid">
              <div className="form-group">
                <label htmlFor="reg-nombre">Nombre *</label>
                <input
                  id="reg-nombre"
                  type="text"
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  placeholder="Juan"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-segundo-nombre">Segundo nombre</label>
                <input
                  id="reg-segundo-nombre"
                  type="text"
                  value={segundoNombre}
                  onChange={(e) => setSegundoNombre(e.target.value)}
                  placeholder="Carlos (opcional)"
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-apellido-paterno">Apellido paterno *</label>
                <input
                  id="reg-apellido-paterno"
                  type="text"
                  value={apellidoPaterno}
                  onChange={(e) => setApellidoPaterno(e.target.value)}
                  placeholder="Perez"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-apellido-materno">Apellido materno *</label>
                <input
                  id="reg-apellido-materno"
                  type="text"
                  value={apellidoMaterno}
                  onChange={(e) => setApellidoMaterno(e.target.value)}
                  placeholder="Lopez"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-fecha-nacimiento">Fecha de nacimiento *</label>
                <input
                  id="reg-fecha-nacimiento"
                  type="date"
                  value={fechaNacimiento}
                  onChange={(e) => setFechaNacimiento(e.target.value)}
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-sexo">Sexo *</label>
                <select
                  id="reg-sexo"
                  value={sexo}
                  onChange={(e) => setSexo(e.target.value as Sexo)}
                >
                  <option value="M">Masculino (M)</option>
                  <option value="F">Femenino (F)</option>
                  <option value="X">No binario (X)</option>
                </select>
              </div>
              <div className="form-group">
                <label htmlFor="reg-curp">CURP (18 caracteres) *</label>
                <input
                  id="reg-curp"
                  type="text"
                  maxLength={18}
                  value={curp}
                  onChange={(e) => setCurp(e.target.value.toUpperCase())}
                  placeholder="PELJ950815HDFRPR01"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-rfc">RFC (13 caracteres) *</label>
                <input
                  id="reg-rfc"
                  type="text"
                  maxLength={13}
                  value={rfc}
                  onChange={(e) => setRfc(e.target.value.toUpperCase())}
                  placeholder="PELJ950815XXX"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-estado-civil">Estado civil *</label>
                <select
                  id="reg-estado-civil"
                  value={estadoCivil}
                  onChange={(e) => setEstadoCivil(e.target.value as EstadoCivil)}
                >
                  <option value="SOLTERO">Soltero(a)</option>
                  <option value="CASADO">Casado(a)</option>
                  <option value="DIVORCIADO">Divorciado(a)</option>
                  <option value="VIUDO">Viudo(a)</option>
                  <option value="UNION_LIBRE">Unión libre</option>
                </select>
              </div>
            </div>
          </fieldset>
        )}

        {currentStep === 2 && (
          <fieldset
            key="step-2"
            className={`register-fieldset wizard-slide-card ${slideAnimClass}`}
            disabled={loading}
          >
            <legend className="register-legend">
              2. {activeMeta.title} — {activeMeta.subtitle}
            </legend>
            <div className="register-grid">
              <div className="form-group">
                <label htmlFor="reg-correo">Correo electrónico *</label>
                <input
                  id="reg-correo"
                  type="email"
                  value={correo}
                  onChange={(e) => setCorreo(e.target.value)}
                  placeholder="cliente@correo.com"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-telefono">Teléfono móvil (10 dígitos) *</label>
                <input
                  id="reg-telefono"
                  type="tel"
                  maxLength={10}
                  value={telefonoMovil}
                  onChange={(e) =>
                    setTelefonoMovil(e.target.value.replace(/\D/g, ''))
                  }
                  placeholder="5512345678"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-telefono-alt">Teléfono alternativo</label>
                <input
                  id="reg-telefono-alt"
                  type="tel"
                  maxLength={10}
                  value={telefonoAlternativo}
                  onChange={(e) =>
                    setTelefonoAlternativo(e.target.value.replace(/\D/g, ''))
                  }
                  placeholder="5587654321 (opcional)"
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-ocupacion">Ocupación *</label>
                <input
                  id="reg-ocupacion"
                  type="text"
                  value={ocupacion}
                  onChange={(e) => setOcupacion(e.target.value)}
                  placeholder="Ingeniero de Software"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-empresa">Empresa *</label>
                <input
                  id="reg-empresa"
                  type="text"
                  value={empresa}
                  onChange={(e) => setEmpresa(e.target.value)}
                  placeholder="Tech Solutions SA"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-ingreso">Ingreso mensual (MXN) *</label>
                <input
                  id="reg-ingreso"
                  type="number"
                  step="0.01"
                  min="1"
                  value={ingresoMensual}
                  onChange={(e) => setIngresoMensual(e.target.value)}
                  placeholder="25000.00"
                  required
                />
              </div>
            </div>
          </fieldset>
        )}

        {currentStep === 3 && (
          <fieldset
            key="step-3"
            className={`register-fieldset wizard-slide-card ${slideAnimClass}`}
            disabled={loading}
          >
            <legend className="register-legend">
              3. {activeMeta.title} — {activeMeta.subtitle}
            </legend>
            <div className="register-grid">
              <div className="form-group">
                <label htmlFor="reg-calle">Calle *</label>
                <input
                  id="reg-calle"
                  type="text"
                  value={calle}
                  onChange={(e) => setCalle(e.target.value)}
                  placeholder="Av. Insurgentes Sur"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-num-ext">Número exterior *</label>
                <input
                  id="reg-num-ext"
                  type="text"
                  value={numeroExterior}
                  onChange={(e) => setNumeroExterior(e.target.value)}
                  placeholder="1602"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-num-int">Número interior</label>
                <input
                  id="reg-num-int"
                  type="text"
                  value={numeroInterior}
                  onChange={(e) => setNumeroInterior(e.target.value)}
                  placeholder="Piso 4 (opcional)"
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-colonia">Colonia *</label>
                <input
                  id="reg-colonia"
                  type="text"
                  value={colonia}
                  onChange={(e) => setColonia(e.target.value)}
                  placeholder="Crédito Constructor"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-municipio">Municipio o Alcaldía *</label>
                <input
                  id="reg-municipio"
                  type="text"
                  value={municipio}
                  onChange={(e) => setMunicipio(e.target.value)}
                  placeholder="Benito Juárez"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-estado">Estado *</label>
                <input
                  id="reg-estado"
                  type="text"
                  value={estado}
                  onChange={(e) => setEstado(e.target.value)}
                  placeholder="Ciudad de México"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-cp">Código postal (5 dígitos) *</label>
                <input
                  id="reg-cp"
                  type="text"
                  maxLength={5}
                  value={codigoPostal}
                  onChange={(e) =>
                    setCodigoPostal(e.target.value.replace(/\D/g, ''))
                  }
                  placeholder="03940"
                  required
                />
              </div>
            </div>
          </fieldset>
        )}

        {currentStep === 4 && (
          <fieldset
            key="step-4"
            className={`register-fieldset wizard-slide-card ${slideAnimClass}`}
            disabled={loading}
          >
            <legend className="register-legend">
              4. {activeMeta.title} — {activeMeta.subtitle}
            </legend>
            <div className="register-grid register-grid-single">
              <div className="form-group">
                <label htmlFor="reg-password">Contraseña *</label>
                <input
                  id="reg-password"
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Mínimo 8 caracteres (A-z, 0-9, símbolo)"
                  autoComplete="new-password"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-confirm-password">Confirmar contraseña *</label>
                <input
                  id="reg-confirm-password"
                  type="password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  placeholder="Repita su contraseña"
                  autoComplete="new-password"
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-pin">PIN transaccional (4 a 6 dígitos) *</label>
                <input
                  id="reg-pin"
                  type="password"
                  inputMode="numeric"
                  maxLength={6}
                  value={pin}
                  onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))}
                  placeholder="1234"
                  autoComplete="off"
                  required
                />
              </div>
            </div>
          </fieldset>
        )}
      </div>

      <div className="wizard-nav-actions">
        {currentStep > 1 && (
          <button
            type="button"
            disabled={loading}
            onClick={handlePreviousStep}
            className="btn-secondary"
          >
            Anterior
          </button>
        )}

        <button
          type="submit"
          disabled={loading}
          aria-busy={loading}
          className="btn-primary wizard-next-btn"
        >
          {currentStep < WIZARD_STEPS.length
            ? 'Continuar'
            : loading
              ? 'Registrando cuenta...'
              : 'Crear Cuenta Digital'}
        </button>
      </div>
    </form>
  )
}
