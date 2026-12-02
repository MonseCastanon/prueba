import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters'
import type { HistorialCompraItem } from '../services/historyService'

interface HistoryItemDetailProps {
  readonly item: HistorialCompraItem | null
  readonly onClose: () => void
}

export function HistoryItemDetail({ item, onClose }: HistoryItemDetailProps) {
  if (!item) {
    return null
  }

  const legendText = item.legend?.trim() ?? ''

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="history-detail-title"
    >
      <div className="modal-card">
        <h2 id="history-detail-title">Detalle de Compra Exitosa</h2>
        <dl className="summary-list">
          <div>
            <dt>ID Transacción:</dt>
            <dd>{item.idTransaccion}</dd>
          </div>
          <div>
            <dt>Producto:</dt>
            <dd>
              {item.descripcionProducto} (#{item.idProducto})
            </dd>
          </div>
          <div>
            <dt>Referencia:</dt>
            <dd>{item.referenciaEnmascarada}</dd>
          </div>
          <div>
            <dt>Importe:</dt>
            <dd>{formatCurrency(item.monto)}</dd>
          </div>
          <div>
            <dt>Estatus del ticket:</dt>
            <dd>{item.estado ?? 'EXITOSA'}</dd>
          </div>
          <div>
            <dt>Folio / Autorización:</dt>
            <dd>{item.autorizacionProveedor ?? '—'}</dd>
          </div>
          <div>
            <dt>Fecha de operación:</dt>
            <dd>{formatDateTime(item.fechaEnvio)}</dd>
          </div>
        </dl>
        {legendText && (
          <div className="pdp-legend-box" style={{ marginTop: '1rem', marginBottom: '1rem' }}>
            <span className="pdp-legend-title">Leyenda del producto</span>
            <p className="detail-legend">{legendText}</p>
          </div>
        )}
        <div className="modal-actions">
          <button type="button" onClick={onClose} className="btn-primary">
            Cerrar
          </button>
        </div>
      </div>
    </div>
  )
}
