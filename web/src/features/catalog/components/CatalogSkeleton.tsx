const SKELETON_CARDS = [0, 1, 2, 3]

export function CatalogSkeleton() {
  return (
    <div
      className="product-grid catalog-skeleton"
      aria-busy="true"
      aria-label="Cargando catálogo de productos"
      data-testid="catalog-skeleton"
    >
      {SKELETON_CARDS.map((index) => (
        <article
          key={index}
          className="product-card ml-promo-card skeleton-card"
        >
          <div className="ml-card-content">
            <span
              className="skeleton-block"
              style={{ width: '42%', height: '0.75rem' }}
            />
            <span
              className="skeleton-block"
              style={{ width: '85%', height: '1.35rem', marginTop: '0.35rem' }}
            />
            <span
              className="skeleton-block"
              style={{ width: '55%', height: '1.15rem', marginTop: '0.25rem' }}
            />
            <div className="ml-card-actions" style={{ marginTop: '1rem' }}>
              <span
                className="skeleton-block"
                style={{ width: '105px', height: '2.25rem', borderRadius: '0.375rem' }}
              />
              <span
                className="skeleton-block"
                style={{ width: '105px', height: '2.25rem', borderRadius: '0.375rem' }}
              />
            </div>
          </div>
          <div
            className="ml-card-visual"
            style={{ backgroundColor: '#f1f5f9', borderLeft: '1px solid #e2e8f0' }}
          >
            <span
              className="skeleton-block"
              style={{ width: '76px', height: '76px', borderRadius: '0.75rem' }}
            />
          </div>
        </article>
      ))}
    </div>
  )
}
