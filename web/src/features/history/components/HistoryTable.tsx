import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters'
import type { HistorialCompraItem } from '../services/historyService'

interface HistoryTableProps {
  readonly items: HistorialCompraItem[]
  readonly onSelectItem: (item: HistorialCompraItem) => void
}

export function HistoryTable({ items, onSelectItem }: HistoryTableProps) {
  if (items.length === 0) {
    return (
      <div className="empty-state">
        <p>Aún no cuenta con compras exitosas registradas en su historial.</p>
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
            <th scope="col">Folio / Autorización</th>
            <th scope="col">Acciones</th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.idTransaccion}>
              <td>{formatDateTime(item.fechaEnvio)}</td>
              <td>{item.descripcionProducto}</td>
              <td>{item.referenciaEnmascarada}</td>
              <td>{formatCurrency(item.monto)}</td>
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
          ))}
        </tbody>
      </table>
    </div>
  )
}
