import type { SesionConflictoResponse } from '../types/authTypes'

interface SessionConflictModalProps {
  readonly conflict: SesionConflictoResponse | null
  readonly loading: boolean
  readonly onConfirmForceClose: () => Promise<void>
  readonly onCancel: () => void
}

export function SessionConflictModal({
  conflict,
  loading,
  onConfirmForceClose,
  onCancel,
}: SessionConflictModalProps) {
  if (!conflict) {
    return null
  }

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="conflict-modal-title"
    >
      <div className="modal-card">
        <h2 id="conflict-modal-title">Sesión activa detectada</h2>
        <p className="modal-subtitle">
          Ya tiene una sesión activa en otro dispositivo ({conflict.plataforma}). ¿Desea cerrarla para continuar aquí?
        </p>
        <div className="modal-actions">
          <button
            type="button"
            onClick={onCancel}
            disabled={loading}
            className="btn-secondary"
          >
            Cancelar
          </button>
          <button
            type="button"
            onClick={() => void onConfirmForceClose()}
            disabled={loading}
            aria-busy={loading}
            className="btn-danger"
          >
            {loading ? 'Cerrando...' : 'Cerrar sesión'}
          </button>
        </div>
      </div>
    </div>
  )
}
