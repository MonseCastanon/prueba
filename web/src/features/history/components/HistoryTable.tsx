import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters'
import type { HistorialCompraItem } from '../services/historyService'

interface HistoryTableProps {
  readonly items: HistorialCompraItem[]
  readonly onSelectItem: (item: HistorialCompraItem) => void
}

function resolveStatusBadge(estado?: string): { label: string; className: string } {
  const normalized = (estado ?? 'EXITOSA').trim().toUpperCase()
  if (normalized === 'EXITOSA') {
    return { label: 'PAGADO', className: 'badge badge-success' }
  }
  if (
    normalized === 'PENDIENTE' ||
    normalized === 'ENVIADA' ||
    normalized === 'INCIERTA' ||
    normalized === 'REVISION_MANUAL'
  ) {
    return { label: normalized === 'INCIERTA' ? 'INCIERTA (SIN CARGO)' : 'PENDIENTE', className: 'badge badge-warning' }
  }
  return { label: 'NO REALIZADA (SIN CARGO)', className: 'badge badge-danger' }
}

export function HistoryTable({ items, onSelectItem }: HistoryTableProps) {
  if (items.length === 0) {
    return (
      <div className="empty-state">
        <p>Aún no cuenta con tickets registrados en su historial.</p>
      </div>
    )
  }

  return (
    <div className="table-responsive">
      <table className="history-table">
        <thead>
          <tr>
            <th scope="col">Fecha</th>
            <th scope="col">Producto</th>
            <th scope="col">Referencia</th>
            <th scope="col">Importe</th>
            <th scope="col">Estatus</th>
            <th scope="col">Folio / Autorización</th>
            <th scope="col">Acciones</th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => {
            const statusInfo = resolveStatusBadge(item.estado)
            return (
              <tr key={item.idTransaccion}>
                <td>{formatDateTime(item.fechaEnvio)}</td>
                <td>
                  <div>{item.descripcionProducto}</div>
                  {item.legend?.trim() && (
                    <span className="history-item-legend" title={item.legend.trim()}>
                      {item.legend.trim()}
                    </span>
                  )}
                </td>
                <td>{item.referenciaEnmascarada}</td>
                <td>{formatCurrency(item.monto)}</td>
                <td>
                  <span className={statusInfo.className}>{statusInfo.label}</span>
                </td>
                <td>{item.autorizacionProveedor ?? '—'}</td>
                <td>
                  <button
                    type="button"
                    onClick={() => onSelectItem(item)}
                    className="btn-secondary"
                  >
                    Ver comprobante
                  </button>
                </td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}
