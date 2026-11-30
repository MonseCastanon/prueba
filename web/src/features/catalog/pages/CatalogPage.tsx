import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { CatalogSkeleton } from '../components/CatalogSkeleton'
import { FilterCategory } from '../components/FilterCategory'
import { ProductGrid } from '../components/ProductGrid'
import { useCatalog } from '../hooks/useCatalog'

export function CatalogPage() {
  const {
    filteredProducts,
    categories,
    selectedCategories,
    searchQuery,
    loading,
    error,
    toggleCategory,
    clearCategories,
    setSearchQuery,
    refresh,
  } = useCatalog()

  return (
    <div className="catalog-page">
      <div className="page-header">
        <div>
          <h1>Catálogo de Productos y Servicios</h1>
          <p>Seleccione una recarga o pago de servicio sincronizado con Gesto Pago.</p>
        </div>
        <button
          type="button"
          onClick={() => void refresh()}
          disabled={loading}
          aria-busy={loading}
          className="btn-secondary"
        >
          Actualizar catálogo
        </button>
      </div>

      <FilterCategory
        categories={categories}
        selectedCategories={selectedCategories}
        searchQuery={searchQuery}
        loading={loading}
        onToggleCategory={toggleCategory}
        onClearCategories={clearCategories}
        onSearchChange={setSearchQuery}
      />

      <ErrorAlert message={error} />

      {loading ? (
        <CatalogSkeleton />
      ) : (
        <ProductGrid products={filteredProducts} />
      )}
    </div>
  )
}
