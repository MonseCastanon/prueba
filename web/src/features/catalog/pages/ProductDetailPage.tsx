import { Link, useLocation, useParams } from 'react-router-dom'
import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { LoadingSpinner } from '../../../shared/components/LoadingSpinner'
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
    return <LoadingSpinner label="Cargando detalle del producto..." />
  }

  if (!product) {
    return (
      <div className="detail-page">
        <ErrorAlert message={error ?? 'El producto solicitado no se encuentra en el catálogo.'} />
        <Link to="/catalogo" className="btn-secondary">
          Volver al catálogo
        </Link>
      </div>
    )
  }

  const numericPrice = Number.parseFloat(product.precio)
  const priceLabel = Number.isNaN(numericPrice) || numericPrice <= 0
    ? 'Monto abierto (definido en checkout)'
    : formatCurrency(numericPrice)

  return (
    <div className="detail-page">
      <div className="detail-card">
        <img
          src="/favicon.svg"
          alt={`Imagen detallada de ${product.producto}`}
          className="detail-image"
          width={96}
          height={96}
        />
        <div className="detail-info">
          <span className="product-category">{product.servicio}</span>
          <h1>{product.producto}</h1>
          <p className="detail-price">
            <strong>Precio:</strong> {priceLabel}
          </p>
          <p>
            <strong>ID Producto:</strong> {product.idProducto} | <strong>ID Servicio:</strong>{' '}
            {product.idServicio}
          </p>
          <p>
            <strong>Referencia solicitada:</strong> {product.tipoReferencia ?? 'Teléfono o contrato'}
          </p>
          {product.legend && <p className="detail-legend">{product.legend}</p>}
          <p>
            <strong>Disponibilidad:</strong>{' '}
            {product.activo === false ? 'No disponible' : 'Disponible para compra inmediata'}
          </p>
          <div className="detail-actions">
            <Link
              to={`/checkout/${product.idProducto}`}
              state={{ product }}
              className="btn-primary"
            >
              Continuar a la compra
            </Link>
            <Link to="/catalogo" className="btn-secondary">
              Volver al catálogo
            </Link>
          </div>
        </div>
      </div>
    </div>
  )
}
