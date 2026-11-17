import { formatDateTime } from '../../../shared/utils/formatters'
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

  const plataformaLabel = conflict.plataforma === 'MOBILE' ? 'Aplicación Móvil' : 'Aplicación Web'

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="conflict-modal-title"
    >
      <div className="modal-card">
        <h2 id="conflict-modal-title">Sesión activa detectada</h2>
        <p>{conflict.mensaje}</p>
        <ul className="conflict-details">
          <li>
            <strong>Dispositivo / Plataforma:</strong> {plataformaLabel} ({conflict.plataforma})
          </li>
          {conflict.fecha && (
            <li>
              <strong>Inicio de sesión:</strong> {formatDateTime(conflict.fecha)}
            </li>
          )}
        </ul>
        <div className="modal-actions">
          <button
            type="button"
            onClick={() => void onConfirmForceClose()}
            disabled={loading}
            aria-busy={loading}
            className="btn-danger"
          >
            {loading
              ? 'Cerrando sesión anterior...'
              : 'Cerrar sesión en el otro dispositivo y continuar aquí'}
          </button>
          <button
            type="button"
            onClick={onCancel}
            disabled={loading}
            className="btn-secondary"
          >
            Cancelar
          </button>
        </div>
      </div>
    </div>
  )
}
