import { useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { LoginForm } from '../components/LoginForm'
import { OtpModal } from '../components/OtpModal'
import { SessionConflictModal } from '../components/SessionConflictModal'
import { useAuth } from '../hooks/useAuth'

export function LoginPage() {
  const {
    isAuthenticated,
    loading,
    error,
    revokedMessage,
    preAuthToken,
    conflictInfo,
    submitLogin,
    confirmForceCloseSession,
    cancelConflict,
    submitOtp,
    requestOtpResend,
    cancelOtpFlow,
    clearRevokedMessage,
  } = useAuth()

  const navigate = useNavigate()

  useEffect(() => {
    if (isAuthenticated) {
      void navigate('/catalogo', { replace: true })
    }
  }, [isAuthenticated, navigate])

  const handleLogin = async (correo: string, password: string) => {
    await submitLogin(correo, password)
  }

  const handleForceClose = async () => {
    await confirmForceCloseSession()
  }

  const handleVerifyOtp = async (codigo: string) => {
    const ok = await submitOtp(codigo)
    if (ok) {
      await navigate('/catalogo', { replace: true })
    }
  }

  return (
    <div className="login-page">
      <div className="login-card">
        <h1>Acceso al Comercio Digital</h1>
        <p className="login-subtitle">
          Inicie sesión con su cuenta y complete la verificación de segundo factor (2FA).
        </p>

        {revokedMessage && (
          <ErrorAlert message={revokedMessage} onDismiss={clearRevokedMessage} />
        )}

        {!preAuthToken && <ErrorAlert message={error} />}

        <LoginForm loading={loading} onSubmit={handleLogin} />

        <div className="auth-switch-container">
          <span>¿Aún no tiene cuenta? </span>
          <Link to="/registro" className="auth-switch-link">
            Regístrese aquí
          </Link>
        </div>
      </div>

      <SessionConflictModal
        conflict={conflictInfo}
        loading={loading}
        onConfirmForceClose={handleForceClose}
        onCancel={cancelConflict}
      />

      <OtpModal
        open={preAuthToken !== null}
        loading={loading}
        error={error}
        onVerify={handleVerifyOtp}
        onResend={requestOtpResend}
        onCancel={cancelOtpFlow}
      />
    </div>
  )
}
