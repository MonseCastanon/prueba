import { Link, useNavigate } from 'react-router-dom'
import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { RegisterForm } from '../components/RegisterForm'
import { useRegistration } from '../hooks/useRegistration'

export function RegisterPage() {
  const { loading, error, registeredClient, submitRegistration } = useRegistration()
  const navigate = useNavigate()

  const primeraCuenta = registeredClient?.cuentas?.[0]

  return (
    <div className="login-page">
      <div className="register-card">
        <h1>Apertura de Cuenta Digital</h1>
        <p className="login-subtitle">
          Complete su onboarding bancario para obtener su cuenta digital y acceso con 2FA.
        </p>

        <ErrorAlert message={error} />

        {registeredClient ? (
          <div role="status" className="success-alert register-success-box">
            <h2>¡Registro completado exitosamente!</h2>
            <p>
              Bienvenido(a),{' '}
              <strong>
                {registeredClient.nombre} {registeredClient.apellidoPaterno}
              </strong>
              . Su usuario de acceso es <strong>{registeredClient.correo}</strong>.
            </p>
            {primeraCuenta && (
              <p>
                Cuenta asignada: <strong>{primeraCuenta.numeroCuenta}</strong> — Saldo
                inicial: <strong>${primeraCuenta.saldo.toFixed(2)} MXN</strong>
              </p>
            )}
            <div className="product-actions">
              <button
                type="button"
                className="btn-primary"
                onClick={() => void navigate('/login')}
              >
                Ir a Iniciar Sesión
              </button>
            </div>
          </div>
        ) : (
          <RegisterForm loading={loading} onSubmit={submitRegistration} />
        )}

        <div className="auth-switch-container">
          <span>¿Ya tiene una cuenta registrada? </span>
          <Link to="/login" className="auth-switch-link">
            Iniciar sesión
          </Link>
        </div>
      </div>
    </div>
  )
}
