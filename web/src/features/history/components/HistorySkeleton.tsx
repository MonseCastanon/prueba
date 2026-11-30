const SKELETON_ROWS = [0, 1, 2, 3, 4]

export function HistorySkeleton() {
  return (
    <div
      className="table-responsive history-skeleton"
      aria-busy="true"
      aria-label="Cargando historial de compras"
      data-testid="history-skeleton"
    >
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
          {SKELETON_ROWS.map((row) => (
            <tr key={row}>
              {[0, 1, 2, 3, 4, 5, 6].map((cell) => (
                <td key={cell}>
                  <span className="skeleton-block" />
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
