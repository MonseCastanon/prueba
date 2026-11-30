import { useState, type FormEvent } from 'react'

interface LoginFormProps {
  readonly loading: boolean
  readonly onSubmit: (correo: string, password: string) => Promise<void>
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export function LoginForm({ loading, onSubmit }: LoginFormProps) {
  const [correo, setCorreo] = useState('')
  const [password, setPassword] = useState('')
  const [validationError, setValidationError] = useState<string | null>(null)
  const [invalidField, setInvalidField] = useState<'correo' | 'password' | null>(null)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const cleanEmail = correo.trim()
    if (!EMAIL_PATTERN.test(cleanEmail)) {
      setValidationError('Ingrese un correo electrónico válido.')
      setInvalidField('correo')
      return
    }
    if (password.length < 4) {
      setValidationError('La contraseña es obligatoria.')
      setInvalidField('password')
      return
    }
    setValidationError(null)
    setInvalidField(null)
    await onSubmit(cleanEmail, password)
  }

  return (
    <form onSubmit={(e) => void handleSubmit(e)} noValidate className="auth-form">
      {validationError && (
        <div role="alert" className="form-validation-error">
          {validationError}
        </div>
      )}
      <div className="form-group">
        <label htmlFor="login-correo">Correo electrónico</label>
        <input
          id="login-correo"
          type="email"
          value={correo}
          onChange={(e) => {
            setCorreo(e.target.value)
            if (invalidField === 'correo') setInvalidField(null)
          }}
          placeholder="usuario@empresa.com"
          autoComplete="email"
          disabled={loading}
          aria-invalid={invalidField === 'correo'}
          className={invalidField === 'correo' ? 'input-error' : undefined}
          required
        />
      </div>
      <div className="form-group">
        <label htmlFor="login-password">Contraseña</label>
        <input
          id="login-password"
          type="password"
          value={password}
          onChange={(e) => {
            setPassword(e.target.value)
            if (invalidField === 'password') setInvalidField(null)
          }}
          placeholder="••••••••"
          autoComplete="current-password"
          disabled={loading}
          aria-invalid={invalidField === 'password'}
          className={invalidField === 'password' ? 'input-error' : undefined}
          required
        />
      </div>
      <button
        type="submit"
        disabled={loading}
        aria-busy={loading}
        className="btn-primary"
      >
        {loading ? 'Validando...' : 'Iniciar Sesión'}
      </button>
    </form>
  )
}
