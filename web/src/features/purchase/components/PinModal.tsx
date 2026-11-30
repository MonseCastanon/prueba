import { useEffect, useState, type FormEvent } from 'react'

interface PinModalProps {
  readonly open: boolean
  readonly isBusy: boolean
  readonly onConfirmPin: (pin: string) => Promise<void>
  readonly onCancel: () => void
}

const PIN_PATTERN = /^\d{4,6}$/

export function PinModal({ open, isBusy, onConfirmPin, onCancel }: PinModalProps) {
  const [pin, setPin] = useState('')
  const [localError, setLocalError] = useState<string | null>(null)

  useEffect(() => {
    if (open) {
      setPin('')
      setLocalError(null)
    }
  }, [open])

  if (!open) {
    return null
  }

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    if (isBusy) {
      return
    }
    const clean = pin.trim()
    if (!PIN_PATTERN.test(clean)) {
      setLocalError('El PIN transaccional debe contener entre 4 y 6 dígitos numéricos.')
      return
    }
    setLocalError(null)
    await onConfirmPin(clean)
  }

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="pin-modal-title"
    >
      <div className="modal-card pin-modal-card">
        <div className="pin-modal-badge" aria-hidden="true">
          <span className="material-symbols-outlined">lock</span>
        </div>
        <h2 id="pin-modal-title">Autorización con PIN Transaccional</h2>
        <p className="modal-subtitle">
          Ingrese su PIN de seguridad de 4 a 6 dígitos para autorizar el cargo.
        </p>

        {localError && (
          <div role="alert" className="error-alert">
            {localError}
          </div>
        )}

        <form onSubmit={(e) => void handleSubmit(e)} noValidate>
          <div className="form-group">
            <label htmlFor="pin-input">PIN Transaccional</label>
            <input
              id="pin-input"
              type="password"
              inputMode="numeric"
              maxLength={6}
              value={pin}
              onChange={(e) => {
                setPin(e.target.value.replace(/\D/g, ''))
                if (localError) setLocalError(null)
              }}
              placeholder="••••"
              autoComplete="off"
              aria-invalid={Boolean(localError)}
              className={
                localError ? 'pin-security-input input-error' : 'pin-security-input'
              }
              disabled={isBusy}
              required
            />
          </div>
          <div className="modal-actions">
            <button
              type="submit"
              disabled={isBusy}
              aria-busy={isBusy}
              className="btn-primary"
            >
              {isBusy ? 'Procesando pago...' : 'Confirmar y Pagar'}
            </button>
            <button
              type="button"
              onClick={onCancel}
              disabled={isBusy}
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
