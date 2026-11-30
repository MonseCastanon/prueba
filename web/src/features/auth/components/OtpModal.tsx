import { useEffect, useState, type FormEvent } from 'react'

interface OtpModalProps {
  readonly open: boolean
  readonly loading: boolean
  readonly error: string | null
  readonly initialSeconds?: number
  readonly resendCooldownSeconds?: number
  readonly onVerify: (codigo: string) => Promise<void>
  readonly onResend: () => Promise<boolean>
  readonly onCancel: () => void
}

const OTP_REGEX = /^\d{6}$/

export function OtpModal({
  open,
  loading,
  error,
  initialSeconds = 180,
  resendCooldownSeconds = 60,
  onVerify,
  onResend,
  onCancel,
}: OtpModalProps) {
  const [codigo, setCodigo] = useState('')
  const [secondsLeft, setSecondsLeft] = useState(initialSeconds)
  const [resendCooldown, setResendCooldown] = useState(resendCooldownSeconds)
  const [localError, setLocalError] = useState<string | null>(null)
  const [resendSuccess, setResendSuccess] = useState<string | null>(null)

  useEffect(() => {
    if (!open) {
      return
    }
    setCodigo('')
    setSecondsLeft(initialSeconds)
    setResendCooldown(resendCooldownSeconds)
    setLocalError(null)
    setResendSuccess(null)
  }, [open, initialSeconds, resendCooldownSeconds])

  useEffect(() => {
    if (!open || secondsLeft <= 0) {
      return
    }
    const timer = window.setInterval(() => {
      setSecondsLeft((prev) => (prev > 0 ? prev - 1 : 0))
    }, 1000)
    return () => window.clearInterval(timer)
  }, [open, secondsLeft])

  useEffect(() => {
    if (!open || resendCooldown <= 0) {
      return
    }
    const timer = window.setInterval(() => {
      setResendCooldown((prev) => (prev > 0 ? prev - 1 : 0))
    }, 1000)
    return () => window.clearInterval(timer)
  }, [open, resendCooldown])

  if (!open) {
    return null
  }

  const formatCountdown = (totalSeconds: number): string => {
    const mins = Math.floor(totalSeconds / 60)
    const secs = totalSeconds % 60
    return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
  }

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const clean = codigo.trim()
    if (!OTP_REGEX.test(clean)) {
      setLocalError('El código debe contener exactamente 6 dígitos numéricos.')
      return
    }
    setLocalError(null)
    await onVerify(clean)
  }

  const handleResend = async () => {
    setLocalError(null)
    setResendSuccess(null)
    const sent = await onResend()
    if (sent) {
      setSecondsLeft(initialSeconds)
      setResendCooldown(resendCooldownSeconds)
      setResendSuccess('Se ha enviado un nuevo código a su correo electrónico.')
    }
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="otp-modal-title">
      <div className="modal-card">
        <h2 id="otp-modal-title">Verificación en dos pasos (2FA)</h2>
        <p className="modal-subtitle">
          Ingrese el código de 6 dígitos enviado a su correo electrónico.
        </p>
        <p className="otp-timer" aria-live="polite">
          Tiempo restante: <strong>{formatCountdown(secondsLeft)}</strong>
        </p>

        {(localError || error) && (
          <div role="alert" className="error-alert">
            {localError ?? error}
          </div>
        )}

        {resendSuccess && (
          <output className="success-alert">
            {resendSuccess}
          </output>
        )}

        <form onSubmit={(e) => void handleSubmit(e)} noValidate>
          <div className="form-group">
            <label htmlFor="otp-input">Código de verificación</label>
            <input
              id="otp-input"
              type="text"
              inputMode="numeric"
              maxLength={6}
              value={codigo}
              onChange={(e) => {
                setCodigo(e.target.value.replace(/\D/g, ''))
                if (localError) setLocalError(null)
              }}
              placeholder="123456"
              disabled={loading || secondsLeft === 0}
              aria-invalid={Boolean(localError || error)}
              className={localError || error ? 'input-error' : undefined}
              required
            />
          </div>

          <div className="modal-actions">
            <button
              type="submit"
              disabled={loading || secondsLeft === 0}
              aria-busy={loading}
              className="btn-primary"
            >
              {loading ? 'Verificando...' : 'Verificar Código'}
            </button>
            <button
              type="button"
              onClick={() => void handleResend()}
              disabled={loading || resendCooldown > 0}
              className="btn-secondary"
            >
              {resendCooldown > 0
                ? `Reenviar código (${resendCooldown}s)`
                : 'Reenviar código'}
            </button>
            <button
              type="button"
              onClick={onCancel}
              disabled={loading}
              className="btn-cancel"
            >
              Cancelar
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
