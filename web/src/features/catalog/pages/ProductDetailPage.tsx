import { Link, useLocation, useParams } from 'react-router-dom'
import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { formatCurrency } from '../../../shared/utils/formatters'
import { useCatalog } from '../hooks/useCatalog'
import type { CatalogProduct } from '../services/catalogService'

interface LocationState {
  readonly product?: CatalogProduct
}

export function ProductDetailPage() {
  const { idProducto } = useParams<{ idProducto: string }>()
  const location = useLocation()
  const state = location.state as LocationState | null
  const { findById, loading, error } = useCatalog()

  const numericId = Number(idProducto)
  const product = state?.product ?? findById(numericId)

  if (loading && !product) {
    return (
      <div className="detail-page" aria-busy="true" data-testid="pdp-skeleton">
        <div className="pdp-layout">
          <div className="detail-card pdp-main-card">
            <div className="pdp-hero-banner" style={{ backgroundColor: '#e2e8f0' }}>
              <div className="pdp-hero-text">
                <span className="skeleton-block" style={{ width: '35%', height: '0.9rem' }} />
                <span
                  className="skeleton-block"
                  style={{ width: '75%', height: '1.8rem', marginTop: '0.6rem' }}
                />
              </div>
            </div>
            <div className="pdp-body">
              <div className="pdp-specs-grid">
                {[0, 1, 2, 3].map((idx) => (
                  <div key={idx} className="pdp-spec-item">
                    <span className="skeleton-block" style={{ width: '50%', height: '0.75rem' }} />
                    <span className="skeleton-block" style={{ width: '80%', height: '1rem' }} />
                  </div>
                ))}
              </div>
            </div>
          </div>
          <aside className="pdp-purchase-sidebar">
            <span className="skeleton-block" style={{ width: '60%', height: '1rem' }} />
            <span className="skeleton-block" style={{ width: '80%', height: '2rem' }} />
            <span className="skeleton-block" style={{ width: '100%', height: '2.75rem' }} />
          </aside>
        </div>
      </div>
    )
  }

  if (!product) {
    return (
      <div className="detail-page">
        <ErrorAlert
          message={error ?? 'El producto solicitado no se encuentra en el catálogo.'}
        />
        <Link to="/catalogo" className="btn-secondary">
          Volver al catálogo
        </Link>
      </div>
    )
  }

  const numericPrice = Number.parseFloat(product.precio)
  const isVariablePrice = Number.isNaN(numericPrice) || numericPrice <= 0
  const priceLabel = isVariablePrice
    ? 'Monto abierto (definido en checkout)'
    : formatCurrency(numericPrice)

  const visualThemeClass =
    product.idServicio % 2 === 0 ? 'ml-visual-dark' : 'ml-visual-blue'
  const isAvailable = product.activo !== false

  return (
    <div className="detail-page">
      <nav className="pdp-breadcrumb" aria-label="Ruta de navegación">
        <Link to="/catalogo" className="pdp-breadcrumb-link">
          Catálogo
        </Link>
        <span className="pdp-breadcrumb-sep">/</span>
        <span className="pdp-breadcrumb-cat">{product.servicio}</span>
        <span className="pdp-breadcrumb-sep">/</span>
        <span className="pdp-breadcrumb-current">{product.producto}</span>
      </nav>

      <div className="pdp-layout">
        <div className="detail-card pdp-main-card">
          <div className={`pdp-hero-banner ${visualThemeClass}`}>
            <div className="pdp-hero-text">
              <span className="product-category pdp-eyebrow">{product.servicio}</span>
              <h1>{product.producto}</h1>
              <span className="pdp-instant-pill">
                <span className="material-symbols-outlined pdp-inline-icon" aria-hidden="true">
                  bolt
                </span>
                Acreditación en línea vía Gesto Pago
              </span>
            </div>
            <div className="pdp-hero-artwork">
              <img
                src="/favicon.svg"
                alt={`Imagen detallada de ${product.producto}`}
                className="detail-image pdp-hero-image"
                width={104}
                height={104}
              />
            </div>
          </div>

          <div className="detail-info pdp-body">
            <h2 className="pdp-section-title">Especificaciones del Servicio</h2>

            <div className="pdp-specs-grid">
              <div className="pdp-spec-item">
                <span className="pdp-spec-label">Referencia solicitada</span>
                <strong className="pdp-spec-value">
                  {product.tipoReferencia ?? 'Teléfono o número de contrato'}
                </strong>
              </div>

              <div className="pdp-spec-item">
                <span className="pdp-spec-label">Identificadores de Switch</span>
                <strong className="pdp-spec-value">
                  ID Producto: {product.idProducto} • ID Servicio: {product.idServicio}
                </strong>
              </div>

              <div className="pdp-spec-item">
                <span className="pdp-spec-label">Modalidad de importe</span>
                <strong className="pdp-spec-value">
                  {isVariablePrice ? 'Importe personalizable' : 'Importe fijo oficial'}
                </strong>
              </div>

              <div className="pdp-spec-item">
                <span className="pdp-spec-label">Disponibilidad</span>
                <strong className="pdp-spec-value">
                  {isAvailable ? 'Disponible para compra inmediata' : 'No disponible'}
                </strong>
              </div>
            </div>

            {product.legend && (
              <div className="pdp-legend-box">
                <span className="pdp-legend-title">Información importante del proveedor</span>
                <p className="detail-legend">{product.legend}</p>
              </div>
            )}
          </div>
        </div>

        <aside className="pdp-purchase-sidebar" aria-label="Acciones de compra">
          <div className="pdp-status-row">
            <span
              className={
                isAvailable ? 'pdp-status-dot available' : 'pdp-status-dot unavailable'
              }
            />
            <span className="pdp-status-text">
              {isAvailable ? 'Servicio activo en el switch' : 'Temporalmente inactivo'}
            </span>
          </div>

          <div className="pdp-price-block">
            <span className="pdp-price-caption">Precio del servicio</span>
            <p className="detail-price pdp-price-amount">{priceLabel}</p>
            <span className="pdp-fee-tag">Sin comisión adicional por operación ($0.00 MXN)</span>
          </div>

          <ul className="pdp-trust-list">
            <li>
              <span className="material-symbols-outlined pdp-trust-icon" aria-hidden="true">
                lock
              </span>
              <span>
                <strong>Compra Protegida:</strong> Autorización mediante PIN transaccional.
              </span>
            </li>
            <li>
              <span className="material-symbols-outlined pdp-trust-icon" aria-hidden="true">
                verified_user
              </span>
              <span>
                <strong>Garantía Anti-Doble Cargo:</strong> Clave de idempotencia única por
                operación.
              </span>
            </li>
            <li>
              <span className="material-symbols-outlined pdp-trust-icon" aria-hidden="true">
                receipt_long
              </span>
              <span>
                <strong>Comprobante Oficial:</strong> Folio de autorización instantáneo.
              </span>
            </li>
          </ul>

          <div className="detail-actions pdp-sidebar-actions">
            <Link
              to={`/checkout/${product.idProducto}`}
              state={{ product }}
              className="btn-primary pdp-btn-full"
            >
              Continuar a la compra
            </Link>
            <Link to="/catalogo" className="btn-secondary pdp-btn-full">
              Volver al catálogo
            </Link>
          </div>
        </aside>
      </div>
    </div>
  )
}
