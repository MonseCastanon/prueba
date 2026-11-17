import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { LoadingSpinner } from '../../../shared/components/LoadingSpinner'
import { HistoryItemDetail } from '../components/HistoryItemDetail'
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
          <h1>Historial de Compras Exitosas</h1>
          <p>Operaciones confirmadas ({totalElements} registros).</p>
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
        <LoadingSpinner label="Cargando historial de compras..." />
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
