interface FilterCategoryProps {
  readonly categories: string[]
  readonly selectedCategories: string[]
  readonly searchQuery: string
  readonly loading?: boolean
  readonly onToggleCategory: (category: string) => void
  readonly onClearCategories: () => void
  readonly onSearchChange: (query: string) => void
}

export function FilterCategory({
  categories,
  selectedCategories,
  searchQuery,
  loading = false,
  onToggleCategory,
  onClearCategories,
  onSearchChange,
}: FilterCategoryProps) {
  const allSelected = selectedCategories.length === 0

  return (
    <section className="catalog-filters" aria-label="Filtros de catálogo">
      <div className="search-box">
        <label htmlFor="catalog-search" className="sr-only">
          Buscar producto
        </label>
        <span className="material-symbols-outlined search-icon" aria-hidden="true">
          search
        </span>
        <input
          id="catalog-search"
          type="search"
          className="catalog-search-input"
          value={searchQuery}
          onChange={(e) => onSearchChange(e.target.value)}
          placeholder="Buscar por nombre o servicio..."
        />
        {searchQuery.trim() !== '' && (
          <button
            type="button"
            className="search-clear-btn"
            aria-label="Limpiar búsqueda"
            onClick={() => onSearchChange('')}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              close
            </span>
          </button>
        )}
      </div>

      <div className="category-list-panel">
        <div className="category-list-header">
          <span className="category-list-title">
            Categorías de servicio{' '}
            {selectedCategories.length > 0 && (
              <span className="category-count-badge">
                ({selectedCategories.length} seleccionadas)
              </span>
            )}
          </span>
          <button
            type="button"
            onClick={onClearCategories}
            disabled={allSelected}
            className="category-clear-btn"
          >
            TODAS
          </button>
        </div>

        {loading && categories.length === 0 ? (
          <ul
            className="category-checklist"
            aria-label="Cargando categorías de servicio"
            data-testid="category-skeleton"
          >
            {[0, 1, 2, 3].map((idx) => (
              <li key={idx} className="category-checklist-item">
                <div className="category-checkbox-label">
                  <span
                    className="skeleton-block"
                    style={{ width: '1rem', height: '1rem', minWidth: '1rem' }}
                  />
                  <span
                    className="skeleton-block"
                    style={{ width: `${65 + (idx % 3) * 10}%`, height: '0.9rem' }}
                  />
                </div>
              </li>
            ))}
          </ul>
        ) : (
          <ul className="category-checklist" aria-label="Categorías de servicio">
            {categories.map((category) => {
              const isChecked = selectedCategories.includes(category)
              return (
                <li key={category} className="category-checklist-item">
                  <label
                    className={
                      isChecked
                        ? 'category-checkbox-label checked'
                        : 'category-checkbox-label'
                    }
                  >
                    <input
                      type="checkbox"
                      checked={isChecked}
                      onChange={() => onToggleCategory(category)}
                      className="category-checkbox-input"
                    />
                    <span className="category-checkbox-text">{category}</span>
                  </label>
                </li>
              )
            })}
          </ul>
        )}
      </div>
    </section>
  )
}
