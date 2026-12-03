import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { HistoryItemDetail } from '../components/HistoryItemDetail'
import { HistorySkeleton } from '../components/HistorySkeleton'
import { HistoryTable } from '../components/HistoryTable'
import { useHistory } from '../hooks/useHistory'

export function HistoryPage() {
  const {
    items,
    page,
    totalPages,
    totalElements,
    loading,
    error,
    selectedItem,
    setSelectedItem,
    goToPage,
    refresh,
  } = useHistory()

  return (
    <div className="history-page">
      <div className="page-header">
        <div>
          <h1>Historial de Compras</h1>
          <p>Todos sus tickets registrados ({totalElements} registros).</p>
        </div>
        <button
          type="button"
          onClick={() => void refresh()}
          disabled={loading}
          aria-busy={loading}
          className="btn-secondary"
        >
          Actualizar
        </button>
      </div>

      <ErrorAlert message={error} />

      {loading ? (
        <HistorySkeleton />
      ) : (
        <>
          <HistoryTable items={items} onSelectItem={setSelectedItem} />

          {totalPages > 1 && (
            <nav className="pagination-bar" aria-label="Paginación del historial">
              <button
                type="button"
                onClick={() => void goToPage(page - 1)}
                disabled={page <= 0}
                className="btn-secondary"
              >
                Anterior
              </button>
              <span>
                Página {page + 1} de {totalPages}
              </span>
              <button
                type="button"
                onClick={() => void goToPage(page + 1)}
                disabled={page + 1 >= totalPages}
                className="btn-secondary"
              >
                Siguiente
              </button>
            </nav>
          )}
        </>
      )}

      <HistoryItemDetail item={selectedItem} onClose={() => setSelectedItem(null)} />
    </div>
  )
}
