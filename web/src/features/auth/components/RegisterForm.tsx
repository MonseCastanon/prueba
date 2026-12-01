import { useEffect, useState, type FormEvent } from 'react'
import { classifyError } from '../../../core/api/errorClassifier'
import { authService } from '../services/authService'
import {
  CATALOGO_OCUPACIONES_SINCO,
  CATALOGO_VIALIDADES_SUGERIDAS,
  FALLBACK_ESTADOS_MEXICO,
  onboardingCatalogService,
} from '../services/onboardingCatalogService'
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
const TEXT_FIELD_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,/()&-]+$/
const STREET_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,#/()'-]+$/
const EXT_INT_PATTERN = /^\d{1,5}$/
const STATE_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,/()'-]+$/
const CP_PATTERN = /^[0-9]{5}$/
const PASSWORD_PATTERN =
  /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&._-])[A-Za-z\d@$!%*?&._-]{8,64}$/
const PIN_PATTERN = /^\d{4,6}$/

function normalizeForMatch(raw: string): string {
  return raw
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim()
}

function matchFromCatalog(value: string, catalog: readonly string[]): string {
  const clean = value.trim()
  if (!clean) return ''
  const target = normalizeForMatch(clean)
  const found = catalog.find((item) => normalizeForMatch(item) === target)
  return found ?? clean
}

function sanitizeLettersOnly(raw: string): string {
  return raw.replace(/[^a-zA-ZáéíóúÁÉÍÓÚñÑ ]/g, '').replace(/\s{2,}/g, ' ')
}

function sanitizeDigitsOnly(raw: string): string {
  return raw.replace(/\D/g, '')
}

function sanitizeDecimalOnly(raw: string): string {
  const cleaned = raw.replace(/[^0-9.]/g, '')
  const parts = cleaned.split('.')
  if (parts.length <= 2) {
    return cleaned
  }
  return `${parts[0]}.${parts.slice(1).join('')}`
}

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
  const [emailCodeSent, setEmailCodeSent] = useState(false)
  const [emailOtpCode, setEmailOtpCode] = useState('')
  const [emailVerified, setEmailVerified] = useState(false)
  const [emailSuccessAlert, setEmailSuccessAlert] = useState<string | null>(null)
  const [sendingEmailCode, setSendingEmailCode] = useState(false)
  const [verifyingEmailCode, setVerifyingEmailCode] = useState(false)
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

  // Catálogos dinámicos desde el backend
  const [estadosCatalogo, setEstadosCatalogo] = useState<string[]>([
    ...FALLBACK_ESTADOS_MEXICO,
  ])
  const [municipiosCatalogo, setMunicipiosCatalogo] = useState<string[]>([])
  const [coloniasCatalogo, setColoniasCatalogo] = useState<string[]>([])
  const [callesCatalogo, setCallesCatalogo] = useState<string[]>([
    ...CATALOGO_VIALIDADES_SUGERIDAS,
  ])
  const [verifyingCp, setVerifyingCp] = useState(false)
  const [cpVerified, setCpVerified] = useState(false)
  const [cpFeedback, setCpFeedback] = useState<{
    readonly kind: 'success' | 'error'
    readonly text: string
  } | null>(null)

  // Paso 4: Seguridad
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [pin, setPin] = useState('')
  const [validationError, setValidationError] = useState<string | null>(null)
  const [invalidField, setInvalidField] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    void onboardingCatalogService.getEstadosMexico().then((list) => {
      if (active && list.length > 0) {
        setEstadosCatalogo(list)
      }
    })
    void onboardingCatalogService.getCallesCatalogo().then((list) => {
      if (active && list.length > 0) {
        setCallesCatalogo(list)
      }
    })
    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    let active = true
    const cleanEstado = estado.trim()
    if (cleanEstado.length >= 2) {
      void onboardingCatalogService
        .getMunicipiosPorEstado(cleanEstado)
        .then((list) => {
          if (active) {
            setMunicipiosCatalogo((prev) => {
              const merged = new Set(list)
              if (municipio.trim() && !merged.has(municipio.trim())) {
                merged.add(municipio.trim())
              }
              return list.length > 0 ? Array.from(merged) : prev
            })
          }
        })
    } else {
      setMunicipiosCatalogo([])
    }
    return () => {
      active = false
    }
  }, [estado, municipio])

  useEffect(() => {
    let active = true
    if (codigoPostal.length === 5) {
      setVerifyingCp(true)
      setCpVerified(false)
      setCpFeedback(null)
      void onboardingCatalogService
        .getInfoPorCodigoPostal(codigoPostal)
        .then((items) => {
          if (!active) {
            return
          }
          if (items.length === 0) {
            setCpVerified(false)
            setEstado('')
            setMunicipio('')
            setColonia('')
            setColoniasCatalogo([])
            setCpFeedback({
              kind: 'error',
              text: 'El código postal ingresado no existe o no pudo verificarse.',
            })
            return
          }
          const first = items[0]
          const resolvedEstado = first.estadoNombre
            ? matchFromCatalog(first.estadoNombre, estadosCatalogo)
            : ''
          const resolvedMunicipio = first.municipioAlcaldia?.trim() ?? ''

          if (resolvedEstado) {
            setEstadosCatalogo((prev) =>
              prev.includes(resolvedEstado) ? prev : [resolvedEstado, ...prev],
            )
            setEstado(resolvedEstado)
          }
          if (resolvedMunicipio) {
            setMunicipiosCatalogo((prev) =>
              prev.includes(resolvedMunicipio) ? prev : [resolvedMunicipio, ...prev],
            )
            setMunicipio(resolvedMunicipio)
          }

          const uniqueColonias = Array.from(
            new Set(items.map((i) => i.colonia.trim()).filter(Boolean)),
          )
          setColoniasCatalogo(uniqueColonias)
          if (uniqueColonias.length === 1) {
            setColonia(uniqueColonias[0])
          } else {
            setColonia((prev) => (uniqueColonias.includes(prev) ? prev : ''))
          }

          setCpVerified(true)
          setCpFeedback({
            kind: 'success',
            text: `Código postal verificado: ${resolvedMunicipio}, ${resolvedEstado}.`,
          })

          void onboardingCatalogService
            .getCallesCatalogo({
              codigoPostal,
              estado: resolvedEstado,
              municipio: resolvedMunicipio,
            })
            .then((calles) => {
              if (active && calles.length > 0) {
                setCallesCatalogo(calles)
              }
            })
        })
        .finally(() => {
          if (active) {
            setVerifyingCp(false)
          }
        })
    } else {
      setVerifyingCp(false)
      setCpVerified(false)
      setCpFeedback(null)
      setEstado('')
      setMunicipio('')
      setColonia('')
      setColoniasCatalogo([])
    }
    return () => {
      active = false
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [codigoPostal])

  const clearFieldError = (fieldKey: string) => {
    if (invalidField === fieldKey) {
      setInvalidField(null)
    }
  }

  const handleSendEmailCode = async () => {
    const cleanCorreo = correo.trim().toLowerCase()
    if (!EMAIL_PATTERN.test(cleanCorreo)) {
      setValidationError('Ingrese un correo electrónico válido antes de enviar el código.')
      setInvalidField('reg-correo')
      return
    }
    setSendingEmailCode(true)
    setValidationError(null)
    setInvalidField(null)
    setEmailSuccessAlert(null)
    try {
      await authService.sendRegistrationEmailCode(cleanCorreo)
      setEmailCodeSent(true)
      setEmailVerified(false)
      setEmailSuccessAlert(
        'Se envió un código de verificación de 6 dígitos a su correo electrónico.',
      )
    } catch (err: unknown) {
      const classified = classifyError(err)
      setValidationError(classified.message)
      setInvalidField('reg-correo')
    } finally {
      setSendingEmailCode(false)
    }
  }

  const handleVerifyEmailCode = async () => {
    const cleanCorreo = correo.trim().toLowerCase()
    const cleanCode = emailOtpCode.trim()
    if (!/^\d{6}$/.test(cleanCode)) {
      setValidationError('Ingrese el código de 6 dígitos enviado a su correo.')
      setInvalidField('reg-correo-codigo')
      return
    }
    setVerifyingEmailCode(true)
    setValidationError(null)
    setInvalidField(null)
    try {
      await authService.verifyRegistrationEmailCode(cleanCorreo, cleanCode)
      setEmailVerified(true)
      setEmailSuccessAlert('Correo verificado correctamente.')
    } catch (err: unknown) {
      const classified = classifyError(err)
      setValidationError(classified.message)
      setInvalidField('reg-correo-codigo')
    } finally {
      setVerifyingEmailCode(false)
    }
  }

  const validateStep1 = (): { message: string; field: string } | null => {
    const cleanNombre = nombre.trim()
    if (cleanNombre.length < 2 || !NAME_PATTERN.test(cleanNombre)) {
      return {
        message: 'El nombre es obligatorio y solo debe contener letras.',
        field: 'reg-nombre',
      }
    }
    const cleanSegundo = segundoNombre.trim()
    if (cleanSegundo !== '' && !NAME_PATTERN.test(cleanSegundo)) {
      return {
        message: 'El segundo nombre solo debe contener letras.',
        field: 'reg-segundo-nombre',
      }
    }
    const cleanPaterno = apellidoPaterno.trim()
    if (cleanPaterno.length < 2 || !NAME_PATTERN.test(cleanPaterno)) {
      return {
        message: 'El apellido paterno es obligatorio y solo debe contener letras.',
        field: 'reg-apellido-paterno',
      }
    }
    const cleanMaterno = apellidoMaterno.trim()
    if (cleanMaterno.length < 2 || !NAME_PATTERN.test(cleanMaterno)) {
      return {
        message: 'El apellido materno es obligatorio y solo debe contener letras.',
        field: 'reg-apellido-materno',
      }
    }
    if (!isAdultDate(fechaNacimiento)) {
      return {
        message: 'El solicitante debe ser mayor de 18 años.',
        field: 'reg-fecha-nacimiento',
      }
    }
    const cleanCurp = curp.trim().toUpperCase()
    if (!CURP_PATTERN.test(cleanCurp)) {
      return {
        message: 'Formato de CURP oficial inválido (18 caracteres alfanuméricos).',
        field: 'reg-curp',
      }
    }
    const cleanRfc = rfc.trim().toUpperCase()
    if (!RFC_PATTERN.test(cleanRfc)) {
      return {
        message: 'Formato de RFC de persona física inválido (13 caracteres).',
        field: 'reg-rfc',
      }
    }
    return null
  }

  const validateStep2 = (): { message: string; field: string } | null => {
    const cleanCorreo = correo.trim().toLowerCase()
    if (!EMAIL_PATTERN.test(cleanCorreo)) {
      return {
        message: 'Ingrese un correo electrónico válido.',
        field: 'reg-correo',
      }
    }
    if (!emailVerified) {
      return {
        message:
          'Debe verificar que su correo electrónico exista mediante el código enviado.',
        field: emailCodeSent ? 'reg-correo-codigo' : 'reg-correo',
      }
    }
    const cleanTel = telefonoMovil.trim()
    if (!PHONE_PATTERN.test(cleanTel)) {
      return {
        message: 'El teléfono móvil debe contener exactamente 10 dígitos numéricos.',
        field: 'reg-telefono',
      }
    }
    const cleanTelAlt = telefonoAlternativo.trim()
    if (cleanTelAlt !== '' && !PHONE_PATTERN.test(cleanTelAlt)) {
      return {
        message:
          'El teléfono alternativo debe contener exactamente 10 dígitos numéricos.',
        field: 'reg-telefono-alt',
      }
    }
    const cleanOcupacion = ocupacion.trim()
    if (!cleanOcupacion || !TEXT_FIELD_PATTERN.test(cleanOcupacion)) {
      return {
        message: 'La ocupación es obligatoria y sin caracteres especiales.',
        field: 'reg-ocupacion',
      }
    }
    const cleanEmpresa = empresa.trim()
    if (!cleanEmpresa || !TEXT_FIELD_PATTERN.test(cleanEmpresa)) {
      return {
        message: 'La empresa es obligatoria y sin caracteres especiales.',
        field: 'reg-empresa',
      }
    }
    const ingresoNum = Number(ingresoMensual)
    if (Number.isNaN(ingresoNum) || ingresoNum <= 0) {
      return {
        message: 'El ingreso mensual debe ser mayor a cero.',
        field: 'reg-ingreso',
      }
    }
    return null
  }

  const validateStep3 = (): { message: string; field: string } | null => {
    const cleanCp = codigoPostal.trim()
    if (!CP_PATTERN.test(cleanCp)) {
      return {
        message: 'El código postal debe contener exactamente 5 dígitos numéricos.',
        field: 'reg-cp',
      }
    }
    if (verifyingCp) {
      return {
        message: 'Espere un momento mientras verificamos el código postal.',
        field: 'reg-cp',
      }
    }
    if (!cpVerified) {
      return {
        message:
          'El código postal debe verificarse correctamente para rellenar su estado, municipio y colonia.',
        field: 'reg-cp',
      }
    }
    const cleanEstado = estado.trim()
    if (!cleanEstado || !STATE_PATTERN.test(cleanEstado)) {
      return {
        message: 'Debe seleccionar un estado del catálogo.',
        field: 'reg-estado',
      }
    }
    const cleanMunicipio = municipio.trim()
    if (!cleanMunicipio || !STATE_PATTERN.test(cleanMunicipio)) {
      return {
        message: 'Debe seleccionar un municipio o alcaldía del catálogo.',
        field: 'reg-municipio',
      }
    }
    const cleanColonia = colonia.trim()
    if (!cleanColonia || !STREET_PATTERN.test(cleanColonia)) {
      return {
        message: 'Debe seleccionar una colonia del catálogo correspondiente al código postal.',
        field: 'reg-colonia',
      }
    }
    const cleanCalle = calle.trim()
    if (!cleanCalle || !STREET_PATTERN.test(cleanCalle)) {
      return {
        message: 'Debe seleccionar una calle del catálogo de vialidades.',
        field: 'reg-calle',
      }
    }
    const cleanNumExt = numeroExterior.trim()
    const numExtVal = Number(cleanNumExt)
    if (
      !cleanNumExt ||
      !EXT_INT_PATTERN.test(cleanNumExt) ||
      Number.isNaN(numExtVal) ||
      numExtVal < 1 ||
      numExtVal > 99999
    ) {
      return {
        message:
          'El número exterior es obligatorio y debe ser numérico (rango estándar 1 a 99999).',
        field: 'reg-num-ext',
      }
    }
    const cleanNumInt = numeroInterior.trim()
    if (cleanNumInt !== '') {
      const numIntVal = Number(cleanNumInt)
      if (
        !EXT_INT_PATTERN.test(cleanNumInt) ||
        Number.isNaN(numIntVal) ||
        numIntVal < 1 ||
        numIntVal > 99999
      ) {
        return {
          message:
            'El número interior debe contener únicamente dígitos numéricos (1 a 99999).',
          field: 'reg-num-int',
        }
      }
    }
    return null
  }

  const validateStep4 = (): { message: string; field: string } | null => {
    if (!PASSWORD_PATTERN.test(password)) {
      return {
        message:
          'La contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula, un número y un carácter especial.',
        field: 'reg-password',
      }
    }
    if (password !== confirmPassword) {
      return {
        message: 'La confirmación de contraseña no coincide.',
        field: 'reg-confirm-password',
      }
    }
    const cleanPin = pin.trim()
    if (!PIN_PATTERN.test(cleanPin)) {
      return {
        message: 'El PIN transaccional debe contener entre 4 y 6 dígitos numéricos.',
        field: 'reg-pin',
      }
    }
    return null
  }

  const validateCurrentStep = (
    step: number,
  ): { message: string; field: string } | null => {
    if (step === 1) return validateStep1()
    if (step === 2) return validateStep2()
    if (step === 3) return validateStep3()
    return validateStep4()
  }

  const handlePreviousStep = () => {
    setValidationError(null)
    setInvalidField(null)
    setSlideDirection('prev')
    setCurrentStep((prev) => Math.max(1, prev - 1))
  }

  const handleFormSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    // Si estamos en el paso 2 y el usuario ingresó correo o código y presionó Enter / Continuar:
    // 1) Si ya escribió el código de 6 dígitos pero aún no pulsó "Verificar correo", verificarlo automáticamente.
    // 2) Si aún no ha enviado el código pero el correo es válido, enviar el código automáticamente y mostrar el campo de código.
    if (currentStep === 2 && !emailVerified) {
      const cleanCorreo = correo.trim().toLowerCase()
      const cleanCode = emailOtpCode.trim()
      if (emailCodeSent && /^\d{6}$/.test(cleanCode)) {
        setVerifyingEmailCode(true)
        setValidationError(null)
        setInvalidField(null)
        let verifiedNow = false
        try {
          await authService.verifyRegistrationEmailCode(cleanCorreo, cleanCode)
          setEmailVerified(true)
          setEmailSuccessAlert('Correo verificado correctamente.')
          verifiedNow = true
        } catch (err: unknown) {
          const classified = classifyError(err)
          setValidationError(classified.message)
          setInvalidField('reg-correo-codigo')
          return
        } finally {
          setVerifyingEmailCode(false)
        }
        if (verifiedNow) {
          // Validar el resto de los campos del paso 2 tras verificar el correo
          const cleanTel = telefonoMovil.trim()
          if (!PHONE_PATTERN.test(cleanTel)) {
            setValidationError(
              'El teléfono móvil debe contener exactamente 10 dígitos numéricos.',
            )
            setInvalidField('reg-telefono')
            return
          }
          const cleanTelAlt = telefonoAlternativo.trim()
          if (cleanTelAlt !== '' && !PHONE_PATTERN.test(cleanTelAlt)) {
            setValidationError(
              'El teléfono alternativo debe contener exactamente 10 dígitos numéricos.',
            )
            setInvalidField('reg-telefono-alt')
            return
          }
          const cleanOcupacion = ocupacion.trim()
          if (!cleanOcupacion || !TEXT_FIELD_PATTERN.test(cleanOcupacion)) {
            setValidationError(
              'La ocupación es obligatoria y sin caracteres especiales.',
            )
            setInvalidField('reg-ocupacion')
            return
          }
          const cleanEmpresa = empresa.trim()
          if (!cleanEmpresa || !TEXT_FIELD_PATTERN.test(cleanEmpresa)) {
            setValidationError(
              'La empresa es obligatoria y sin caracteres especiales.',
            )
            setInvalidField('reg-empresa')
            return
          }
          const ingresoNum = Number(ingresoMensual)
          if (Number.isNaN(ingresoNum) || ingresoNum <= 0) {
            setValidationError('El ingreso mensual debe ser mayor a cero.')
            setInvalidField('reg-ingreso')
            return
          }
          setSlideDirection('next')
          setCurrentStep((prev) => prev + 1)
          return
        }
      } else if (!emailCodeSent && EMAIL_PATTERN.test(cleanCorreo)) {
        await handleSendEmailCode()
        return
      }
    }

    const stepError = validateCurrentStep(currentStep)
    if (stepError) {
      setValidationError(stepError.message)
      setInvalidField(stepError.field)
      return
    }
    setValidationError(null)
    setInvalidField(null)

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
                  onChange={(e) => {
                    setNombre(sanitizeLettersOnly(e.target.value))
                    clearFieldError('reg-nombre')
                  }}
                  placeholder="Juan"
                  aria-invalid={invalidField === 'reg-nombre'}
                  className={invalidField === 'reg-nombre' ? 'input-error' : undefined}
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-segundo-nombre">Segundo nombre</label>
                <input
                  id="reg-segundo-nombre"
                  type="text"
                  value={segundoNombre}
                  onChange={(e) => {
                    setSegundoNombre(sanitizeLettersOnly(e.target.value))
                    clearFieldError('reg-segundo-nombre')
                  }}
                  placeholder="Carlos (opcional)"
                  aria-invalid={invalidField === 'reg-segundo-nombre'}
                  className={
                    invalidField === 'reg-segundo-nombre' ? 'input-error' : undefined
                  }
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-apellido-paterno">Apellido paterno *</label>
                <input
                  id="reg-apellido-paterno"
                  type="text"
                  value={apellidoPaterno}
                  onChange={(e) => {
                    setApellidoPaterno(sanitizeLettersOnly(e.target.value))
                    clearFieldError('reg-apellido-paterno')
                  }}
                  placeholder="Perez"
                  aria-invalid={invalidField === 'reg-apellido-paterno'}
                  className={
                    invalidField === 'reg-apellido-paterno' ? 'input-error' : undefined
                  }
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-apellido-materno">Apellido materno *</label>
                <input
                  id="reg-apellido-materno"
                  type="text"
                  value={apellidoMaterno}
                  onChange={(e) => {
                    setApellidoMaterno(sanitizeLettersOnly(e.target.value))
                    clearFieldError('reg-apellido-materno')
                  }}
                  placeholder="Lopez"
                  aria-invalid={invalidField === 'reg-apellido-materno'}
                  className={
                    invalidField === 'reg-apellido-materno' ? 'input-error' : undefined
                  }
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-fecha-nacimiento">Fecha de nacimiento *</label>
                <input
                  id="reg-fecha-nacimiento"
                  type="date"
                  value={fechaNacimiento}
                  onChange={(e) => {
                    setFechaNacimiento(e.target.value)
                    clearFieldError('reg-fecha-nacimiento')
                  }}
                  aria-invalid={invalidField === 'reg-fecha-nacimiento'}
                  className={
                    invalidField === 'reg-fecha-nacimiento' ? 'input-error' : undefined
                  }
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
                  onChange={(e) => {
                    setCurp(
                      e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, ''),
                    )
                    clearFieldError('reg-curp')
                  }}
                  placeholder="PELJ950815HDFRPR01"
                  aria-invalid={invalidField === 'reg-curp'}
                  className={invalidField === 'reg-curp' ? 'input-error' : undefined}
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
                  onChange={(e) => {
                    setRfc(
                      e.target.value.toUpperCase().replace(/[^A-ZÑ&0-9]/g, ''),
                    )
                    clearFieldError('reg-rfc')
                  }}
                  placeholder="PELJ950815XXX"
                  aria-invalid={invalidField === 'reg-rfc'}
                  className={invalidField === 'reg-rfc' ? 'input-error' : undefined}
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
            {emailSuccessAlert && (
              <div role="status" className="success-alert">
                {emailSuccessAlert}
              </div>
            )}
            <div className="register-grid">
              <div className="form-group form-group-full">
                <label htmlFor="reg-correo">Correo electrónico *</label>
                <div className="inline-action-group">
                  <input
                    id="reg-correo"
                    type="email"
                    value={correo}
                    onChange={(e) => {
                      setCorreo(e.target.value)
                      setEmailVerified(false)
                      setEmailCodeSent(false)
                      setEmailOtpCode('')
                      setEmailSuccessAlert(null)
                      clearFieldError('reg-correo')
                    }}
                    placeholder="cliente@correo.com"
                    aria-invalid={invalidField === 'reg-correo'}
                    className={
                      invalidField === 'reg-correo' ? 'input-error' : undefined
                    }
                    required
                  />
                  <button
                    type="button"
                    disabled={loading || sendingEmailCode || emailVerified}
                    onClick={() => void handleSendEmailCode()}
                    className="btn-secondary"
                  >
                    {emailVerified
                      ? 'Verificado'
                      : sendingEmailCode
                        ? 'Enviando...'
                        : emailCodeSent
                          ? 'Reenviar código'
                          : 'Enviar código'}
                  </button>
                </div>
              </div>
              {emailCodeSent && !emailVerified && (
                <div className="form-group form-group-full">
                  <label htmlFor="reg-correo-codigo">
                    Código de verificación de correo (6 dígitos) *
                  </label>
                  <div className="inline-action-group">
                    <input
                      id="reg-correo-codigo"
                      type="text"
                      inputMode="numeric"
                      maxLength={6}
                      value={emailOtpCode}
                      onChange={(e) => {
                        setEmailOtpCode(sanitizeDigitsOnly(e.target.value))
                        clearFieldError('reg-correo-codigo')
                      }}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter') {
                          e.preventDefault()
                          void handleVerifyEmailCode()
                        }
                      }}
                      placeholder="123456"
                      aria-invalid={invalidField === 'reg-correo-codigo'}
                      className={
                        invalidField === 'reg-correo-codigo'
                          ? 'input-error'
                          : undefined
                      }
                    />
                    <button
                      type="button"
                      disabled={loading || verifyingEmailCode}
                      onClick={() => void handleVerifyEmailCode()}
                      className="btn-primary"
                    >
                      {verifyingEmailCode ? 'Validando...' : 'Verificar correo'}
                    </button>
                  </div>
                </div>
              )}
              <div className="form-group">
                <label htmlFor="reg-telefono">Teléfono móvil (10 dígitos) *</label>
                <input
                  id="reg-telefono"
                  type="tel"
                  inputMode="numeric"
                  maxLength={10}
                  value={telefonoMovil}
                  onChange={(e) => {
                    setTelefonoMovil(sanitizeDigitsOnly(e.target.value))
                    clearFieldError('reg-telefono')
                  }}
                  placeholder="5512345678"
                  aria-invalid={invalidField === 'reg-telefono'}
                  className={
                    invalidField === 'reg-telefono' ? 'input-error' : undefined
                  }
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-telefono-alt">Teléfono alternativo</label>
                <input
                  id="reg-telefono-alt"
                  type="tel"
                  inputMode="numeric"
                  maxLength={10}
                  value={telefonoAlternativo}
                  onChange={(e) => {
                    setTelefonoAlternativo(sanitizeDigitsOnly(e.target.value))
                    clearFieldError('reg-telefono-alt')
                  }}
                  placeholder="5587654321 (opcional)"
                  aria-invalid={invalidField === 'reg-telefono-alt'}
                  className={
                    invalidField === 'reg-telefono-alt' ? 'input-error' : undefined
                  }
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-ocupacion">Ocupación *</label>
                <select
                  id="reg-ocupacion"
                  value={ocupacion}
                  onChange={(e) => {
                    setOcupacion(e.target.value)
                    clearFieldError('reg-ocupacion')
                  }}
                  aria-invalid={invalidField === 'reg-ocupacion'}
                  className={
                    invalidField === 'reg-ocupacion' ? 'input-error' : undefined
                  }
                  required
                >
                  <option value="">Seleccione su profesión del catálogo...</option>
                  {CATALOGO_OCUPACIONES_SINCO.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </div>
              <div className="form-group">
                <label htmlFor="reg-empresa">Empresa *</label>
                <input
                  id="reg-empresa"
                  type="text"
                  value={empresa}
                  onChange={(e) => {
                    setEmpresa(e.target.value)
                    clearFieldError('reg-empresa')
                  }}
                  placeholder="Tech Solutions SA"
                  aria-invalid={invalidField === 'reg-empresa'}
                  className={invalidField === 'reg-empresa' ? 'input-error' : undefined}
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-ingreso">Ingreso mensual (MXN) *</label>
                <input
                  id="reg-ingreso"
                  type="text"
                  inputMode="decimal"
                  value={ingresoMensual}
                  onChange={(e) => {
                    setIngresoMensual(sanitizeDecimalOnly(e.target.value))
                    clearFieldError('reg-ingreso')
                  }}
                  placeholder="25000.00"
                  aria-invalid={invalidField === 'reg-ingreso'}
                  className={invalidField === 'reg-ingreso' ? 'input-error' : undefined}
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
              <div className="form-group form-group-full">
                <label htmlFor="reg-cp">Código postal (5 dígitos) *</label>
                <input
                  id="reg-cp"
                  type="text"
                  inputMode="numeric"
                  maxLength={5}
                  value={codigoPostal}
                  onChange={(e) => {
                    setCodigoPostal(sanitizeDigitsOnly(e.target.value))
                    clearFieldError('reg-cp')
                  }}
                  placeholder="03940"
                  aria-invalid={invalidField === 'reg-cp' || cpFeedback?.kind === 'error'}
                  className={
                    invalidField === 'reg-cp' || cpFeedback?.kind === 'error'
                      ? 'input-error'
                      : undefined
                  }
                  required
                />
                {verifyingCp && (
                  <span className="field-helper-text">
                    Verificando código postal...
                  </span>
                )}
                {!verifyingCp && cpFeedback && (
                  <span
                    role={cpFeedback.kind === 'error' ? 'alert' : 'status'}
                    className={
                      cpFeedback.kind === 'error'
                        ? 'form-validation-error'
                        : 'success-alert'
                    }
                    style={{ marginTop: '0.4rem', display: 'block' }}
                  >
                    {cpFeedback.text}
                  </span>
                )}
              </div>
              <div className="form-group">
                <label htmlFor="reg-estado">Estado *</label>
                <select
                  id="reg-estado"
                  value={estado}
                  onChange={(e) => {
                    setEstado(e.target.value)
                    clearFieldError('reg-estado')
                  }}
                  disabled={loading || !cpVerified}
                  aria-invalid={invalidField === 'reg-estado'}
                  className={invalidField === 'reg-estado' ? 'input-error' : undefined}
                  required
                >
                  <option value="">
                    {cpVerified
                      ? 'Seleccione el estado...'
                      : 'Ingrese un código postal válido primero'}
                  </option>
                  {estadosCatalogo.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </div>
              <div className="form-group">
                <label htmlFor="reg-municipio">Municipio o Alcaldía *</label>
                <select
                  id="reg-municipio"
                  value={municipio}
                  onChange={(e) => {
                    setMunicipio(e.target.value)
                    clearFieldError('reg-municipio')
                  }}
                  disabled={loading || !cpVerified}
                  aria-invalid={invalidField === 'reg-municipio'}
                  className={
                    invalidField === 'reg-municipio' ? 'input-error' : undefined
                  }
                  required
                >
                  <option value="">
                    {cpVerified
                      ? 'Seleccione el municipio...'
                      : 'Se rellena con el código postal'}
                  </option>
                  {municipiosCatalogo.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </div>
              <div className="form-group">
                <label htmlFor="reg-colonia">Colonia *</label>
                <select
                  id="reg-colonia"
                  value={colonia}
                  onChange={(e) => {
                    setColonia(e.target.value)
                    clearFieldError('reg-colonia')
                  }}
                  disabled={loading || !cpVerified || coloniasCatalogo.length === 0}
                  aria-invalid={invalidField === 'reg-colonia'}
                  className={invalidField === 'reg-colonia' ? 'input-error' : undefined}
                  required
                >
                  <option value="">
                    {cpVerified
                      ? 'Seleccione la colonia del código postal...'
                      : 'Se rellena con el código postal'}
                  </option>
                  {coloniasCatalogo.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </div>
              <div className="form-group">
                <label htmlFor="reg-calle">Calle *</label>
                <select
                  id="reg-calle"
                  value={calle}
                  onChange={(e) => {
                    setCalle(e.target.value)
                    clearFieldError('reg-calle')
                  }}
                  disabled={loading}
                  aria-invalid={invalidField === 'reg-calle'}
                  className={invalidField === 'reg-calle' ? 'input-error' : undefined}
                  required
                >
                  <option value="">Seleccione una calle del catálogo...</option>
                  {callesCatalogo.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </div>
              <div className="form-group">
                <label htmlFor="reg-num-ext">Número exterior *</label>
                <input
                  id="reg-num-ext"
                  type="text"
                  inputMode="numeric"
                  maxLength={5}
                  value={numeroExterior}
                  onChange={(e) => {
                    setNumeroExterior(sanitizeDigitsOnly(e.target.value))
                    clearFieldError('reg-num-ext')
                  }}
                  placeholder="1602 (rango 1-99999)"
                  aria-invalid={invalidField === 'reg-num-ext'}
                  className={invalidField === 'reg-num-ext' ? 'input-error' : undefined}
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-num-int">Número interior (opcional)</label>
                <input
                  id="reg-num-int"
                  type="text"
                  inputMode="numeric"
                  maxLength={5}
                  value={numeroInterior}
                  onChange={(e) => {
                    setNumeroInterior(sanitizeDigitsOnly(e.target.value))
                    clearFieldError('reg-num-int')
                  }}
                  placeholder="402 (solo números)"
                  aria-invalid={invalidField === 'reg-num-int'}
                  className={invalidField === 'reg-num-int' ? 'input-error' : undefined}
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
                  onChange={(e) => {
                    setPassword(e.target.value)
                    clearFieldError('reg-password')
                  }}
                  placeholder="Mínimo 8 caracteres (A-z, 0-9, símbolo)"
                  autoComplete="new-password"
                  aria-invalid={invalidField === 'reg-password'}
                  className={
                    invalidField === 'reg-password' ? 'input-error' : undefined
                  }
                  required
                />
              </div>
              <div className="form-group">
                <label htmlFor="reg-confirm-password">Confirmar contraseña *</label>
                <input
                  id="reg-confirm-password"
                  type="password"
                  value={confirmPassword}
                  onChange={(e) => {
                    setConfirmPassword(e.target.value)
                    clearFieldError('reg-confirm-password')
                  }}
                  placeholder="Repita su contraseña"
                  autoComplete="new-password"
                  aria-invalid={invalidField === 'reg-confirm-password'}
                  className={
                    invalidField === 'reg-confirm-password' ? 'input-error' : undefined
                  }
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
                  onChange={(e) => {
                    setPin(sanitizeDigitsOnly(e.target.value))
                    clearFieldError('reg-pin')
                  }}
                  placeholder="1234"
                  autoComplete="off"
                  aria-invalid={invalidField === 'reg-pin'}
                  className={invalidField === 'reg-pin' ? 'input-error' : undefined}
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
