import { useEffect, useState, type FormEvent } from 'react'
import { CATALOGO_OCUPACIONES_SINCO } from '../../auth/services/onboardingCatalogService'
import type {
  ClienteRegistradoResponse,
  EstadoCivil,
} from '../../auth/types/authTypes'
import type { ProfileEditableValues } from '../hooks/useProfile'

interface ProfileEditFormProps {
  readonly profile: ClienteRegistradoResponse
  readonly saving: boolean
  readonly onSave: (values: ProfileEditableValues) => Promise<boolean>
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const PHONE_PATTERN = /^[0-9]{10}$/
const TEXT_FIELD_PATTERN = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ0-9 .,/()&-]+$/

const ESTADO_CIVIL_OPTIONS: readonly {
  readonly value: EstadoCivil
  readonly label: string
}[] = [
  { value: 'SOLTERO', label: 'Soltero(a)' },
  { value: 'CASADO', label: 'Casado(a)' },
  { value: 'DIVORCIADO', label: 'Divorciado(a)' },
  { value: 'VIUDO', label: 'Viudo(a)' },
  { value: 'UNION_LIBRE', label: 'Unión libre' },
]

function normalizeEstadoCivil(raw?: string): EstadoCivil {
  const upper = raw?.trim().toUpperCase()
  const match = ESTADO_CIVIL_OPTIONS.find((opt) => opt.value === upper)
  return match ? match.value : 'SOLTERO'
}

function sanitizeDecimalOnly(raw: string): string {
  const cleaned = raw.replace(/[^0-9.]/g, '')
  const parts = cleaned.split('.')
  if (parts.length <= 2) {
    return cleaned
  }
  return `${parts[0]}.${parts.slice(1).join('')}`
}

export function ProfileEditForm({ profile, saving, onSave }: ProfileEditFormProps) {
  const [correo, setCorreo] = useState(profile.correo ?? '')
  const [telefonoMovil, setTelefonoMovil] = useState(profile.telefonoMovil ?? '')
  const [telefonoAlternativo, setTelefonoAlternativo] = useState(
    profile.telefonoAlternativo ?? '',
  )
  const [estadoCivil, setEstadoCivil] = useState<EstadoCivil>(() =>
    normalizeEstadoCivil(profile.estadoCivil),
  )
  const [ocupacion, setOcupacion] = useState(profile.ocupacion ?? '')
  const [empresa, setEmpresa] = useState(profile.empresa ?? '')
  const [ingresoMensual, setIngresoMensual] = useState(
    profile.ingresoMensual !== undefined && profile.ingresoMensual !== null
      ? String(profile.ingresoMensual)
      : '',
  )
  const [validationError, setValidationError] = useState<string | null>(null)
  const [invalidField, setInvalidField] = useState<string | null>(null)

  useEffect(() => {
    setCorreo(profile.correo ?? '')
    setTelefonoMovil(profile.telefonoMovil ?? '')
    setTelefonoAlternativo(profile.telefonoAlternativo ?? '')
    setEstadoCivil(normalizeEstadoCivil(profile.estadoCivil))
    setOcupacion(profile.ocupacion ?? '')
    setEmpresa(profile.empresa ?? '')
    setIngresoMensual(
      profile.ingresoMensual !== undefined && profile.ingresoMensual !== null
        ? String(profile.ingresoMensual)
        : '',
    )
  }, [profile])

  const clearFieldError = (fieldId: string) => {
    if (invalidField === fieldId) {
      setInvalidField(null)
    }
  }

  const validateFields = (): { message: string; field: string } | null => {
    const cleanCorreo = correo.trim().toLowerCase()
    if (!EMAIL_PATTERN.test(cleanCorreo)) {
      return {
        message: 'Ingrese un correo electrónico válido.',
        field: 'perfil-correo',
      }
    }
    const cleanTel = telefonoMovil.trim()
    if (!PHONE_PATTERN.test(cleanTel)) {
      return {
        message: 'El teléfono móvil debe contener exactamente 10 dígitos numéricos.',
        field: 'perfil-telefono-movil',
      }
    }
    const cleanTelAlt = telefonoAlternativo.trim()
    if (cleanTelAlt !== '' && !PHONE_PATTERN.test(cleanTelAlt)) {
      return {
        message:
          'El teléfono alternativo debe contener exactamente 10 dígitos numéricos.',
        field: 'perfil-telefono-alt',
      }
    }
    const cleanOcupacion = ocupacion.trim()
    if (!cleanOcupacion || !TEXT_FIELD_PATTERN.test(cleanOcupacion)) {
      return {
        message: 'La ocupación es obligatoria y sin caracteres especiales.',
        field: 'perfil-ocupacion',
      }
    }
    const cleanEmpresa = empresa.trim()
    if (!cleanEmpresa || !TEXT_FIELD_PATTERN.test(cleanEmpresa)) {
      return {
        message: 'La empresa es obligatoria y sin caracteres especiales.',
        field: 'perfil-empresa',
      }
    }
    const ingresoNum = Number(ingresoMensual)
    if (Number.isNaN(ingresoNum) || ingresoNum <= 0) {
      return {
        message: 'El ingreso mensual debe ser mayor a cero.',
        field: 'perfil-ingreso',
      }
    }
    return null
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const errorInfo = validateFields()
    if (errorInfo) {
      setValidationError(errorInfo.message)
      setInvalidField(errorInfo.field)
      return
    }
    setValidationError(null)
    setInvalidField(null)

    await onSave({
      correo: correo.trim().toLowerCase(),
      telefonoMovil: telefonoMovil.trim(),
      telefonoAlternativo: telefonoAlternativo.trim(),
      estadoCivil,
      ocupacion: ocupacion.trim(),
      empresa: empresa.trim(),
      ingresoMensual: Number(ingresoMensual),
    })
  }

  return (
    <section
      className="profile-editable-card"
      aria-labelledby="profile-editable-heading"
    >
      <div className="profile-card-header profile-card-header-blue">
        <div className="profile-header-title-group">
          <h2 id="profile-editable-heading">Contacto y Datos Laborales</h2>
        </div>
      </div>

      <form
        onSubmit={(e) => void handleSubmit(e)}
        noValidate
        className="profile-card-body profile-edit-form"
      >
        {validationError && (
          <div role="alert" className="form-validation-error">
            {validationError}
          </div>
        )}

        <fieldset className="profile-form-fieldset" disabled={saving}>
          <legend className="profile-fieldset-legend">
            <span className="material-symbols-outlined profile-legend-icon" aria-hidden="true">
              contact_mail
            </span>
            <span>Medios de Contacto y Estado Civil</span>
          </legend>

          <div className="register-grid">
            <div className="form-group">
              <label htmlFor="perfil-correo">Correo electrónico *</label>
              <input
                id="perfil-correo"
                type="email"
                maxLength={100}
                value={correo}
                onChange={(e) => {
                  setCorreo(e.target.value)
                  clearFieldError('perfil-correo')
                }}
                placeholder="titular@dominio.com"
                aria-invalid={invalidField === 'perfil-correo'}
                className={invalidField === 'perfil-correo' ? 'input-error' : undefined}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="perfil-estado-civil">Estado civil *</label>
              <select
                id="perfil-estado-civil"
                value={estadoCivil}
                onChange={(e) => setEstadoCivil(e.target.value as EstadoCivil)}
              >
                {ESTADO_CIVIL_OPTIONS.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="perfil-telefono-movil">Teléfono móvil (10 dígitos) *</label>
              <input
                id="perfil-telefono-movil"
                type="tel"
                inputMode="numeric"
                maxLength={10}
                value={telefonoMovil}
                onChange={(e) => {
                  setTelefonoMovil(e.target.value.replace(/\D/g, ''))
                  clearFieldError('perfil-telefono-movil')
                }}
                placeholder="5512345678"
                aria-invalid={invalidField === 'perfil-telefono-movil'}
                className={
                  invalidField === 'perfil-telefono-movil' ? 'input-error' : undefined
                }
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="perfil-telefono-alt">
                Teléfono alternativo (opcional, 10 dígitos)
              </label>
              <input
                id="perfil-telefono-alt"
                type="tel"
                inputMode="numeric"
                maxLength={10}
                value={telefonoAlternativo}
                onChange={(e) => {
                  setTelefonoAlternativo(e.target.value.replace(/\D/g, ''))
                  clearFieldError('perfil-telefono-alt')
                }}
                placeholder="5587654321"
                aria-invalid={invalidField === 'perfil-telefono-alt'}
                className={
                  invalidField === 'perfil-telefono-alt' ? 'input-error' : undefined
                }
              />
            </div>
          </div>
        </fieldset>

        <fieldset className="profile-form-fieldset" disabled={saving}>
          <legend className="profile-fieldset-legend">
            <span className="material-symbols-outlined profile-legend-icon" aria-hidden="true">
              work
            </span>
            <span>Actividad Económica y Laboral</span>
          </legend>

          <div className="register-grid">
            <div className="form-group">
              <label htmlFor="perfil-ocupacion">Ocupación *</label>
              <input
                id="perfil-ocupacion"
                type="text"
                list="perfil-catalogo-ocupaciones"
                maxLength={100}
                value={ocupacion}
                onChange={(e) => {
                  setOcupacion(e.target.value)
                  clearFieldError('perfil-ocupacion')
                }}
                placeholder="Ingeniero de Software"
                aria-invalid={invalidField === 'perfil-ocupacion'}
                className={
                  invalidField === 'perfil-ocupacion' ? 'input-error' : undefined
                }
                required
              />
              <datalist id="perfil-catalogo-ocupaciones">
                {CATALOGO_OCUPACIONES_SINCO.map((item) => (
                  <option key={item} value={item} />
                ))}
              </datalist>
            </div>

            <div className="form-group">
              <label htmlFor="perfil-empresa">Empresa *</label>
              <input
                id="perfil-empresa"
                type="text"
                maxLength={100}
                value={empresa}
                onChange={(e) => {
                  setEmpresa(e.target.value)
                  clearFieldError('perfil-empresa')
                }}
                placeholder="Tech Solutions SA"
                aria-invalid={invalidField === 'perfil-empresa'}
                className={
                  invalidField === 'perfil-empresa' ? 'input-error' : undefined
                }
                required
              />
            </div>

            <div className="form-group profile-form-group-full">
              <label htmlFor="perfil-ingreso">Ingreso mensual (MXN) *</label>
              <input
                id="perfil-ingreso"
                type="text"
                inputMode="decimal"
                value={ingresoMensual}
                onChange={(e) => {
                  setIngresoMensual(sanitizeDecimalOnly(e.target.value))
                  clearFieldError('perfil-ingreso')
                }}
                placeholder="35000.00"
                aria-invalid={invalidField === 'perfil-ingreso'}
                className={
                  invalidField === 'perfil-ingreso' ? 'input-error' : undefined
                }
                required
              />
            </div>
          </div>
        </fieldset>

        <div className="profile-form-actions">
          <button
            type="submit"
            disabled={saving}
            aria-busy={saving}
            className="btn-primary profile-save-btn"
          >
            <span className="material-symbols-outlined profile-btn-icon" aria-hidden="true">
              save
            </span>
            <span>{saving ? 'Guardando cambios...' : 'Guardar Cambios'}</span>
          </button>
        </div>
      </form>
    </section>
  )
}
