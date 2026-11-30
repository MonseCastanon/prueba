import type { EstadoTransaccion } from '../services/purchaseService'

interface ResultStatusBadgeProps {
  readonly estado: EstadoTransaccion
}

export function ResultStatusBadge({ estado }: ResultStatusBadgeProps) {
  const getVariantClass = (): string => {
    switch (estado) {
      case 'EXITOSA':
        return 'badge badge-success'
      case 'RECHAZADA':
      case 'REVERSADA':
        return 'badge badge-danger'
      case 'PENDIENTE':
      case 'ENVIADA':
      case 'INCIERTA':
      case 'REVISION_MANUAL':
        return 'badge badge-warning'
    }
  }

  return (
    <span className={getVariantClass()} data-testid="result-status-badge">
      {estado}
    </span>
  )
}
