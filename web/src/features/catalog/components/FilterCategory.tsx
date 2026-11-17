interface FilterCategoryProps {
  readonly categories: string[]
  readonly selectedCategory: string
  readonly searchQuery: string
  readonly onSelectCategory: (category: string) => void
  readonly onSearchChange: (query: string) => void
}

export function FilterCategory({
  categories,
  selectedCategory,
  searchQuery,
  onSelectCategory,
  onSearchChange,
}: FilterCategoryProps) {
  return (
    <section className="catalog-filters" aria-label="Filtros de catálogo">
      <div className="search-box">
        <label htmlFor="catalog-search" className="sr-only">
          Buscar producto
        </label>
        <input
          id="catalog-search"
          type="search"
          value={searchQuery}
          onChange={(e) => onSearchChange(e.target.value)}
          placeholder="Buscar por nombre o servicio..."
        />
      </div>
      <div className="category-pills" role="group" aria-label="Categorías de servicio">
        {categories.map((category) => {
          const isActive = category === selectedCategory
          return (
            <button
              key={category}
              type="button"
              onClick={() => onSelectCategory(category)}
              aria-pressed={isActive}
              className={isActive ? 'pill active' : 'pill'}
            >
              {category}
            </button>
          )
        })}
      </div>
    </section>
  )
}
