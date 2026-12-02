import { Link } from 'react-router-dom'
import { formatCurrency } from '../../../shared/utils/formatters'
import type { CatalogProduct } from '../services/catalogService'

interface ProductCardProps {
  readonly product: CatalogProduct
}

export function ProductCard({ product }: ProductCardProps) {
  const numericPrice = Number.parseFloat(product.precio)
  const priceLabel =
    Number.isNaN(numericPrice) || numericPrice <= 0
      ? 'MONTO VARIABLE'
      : formatCurrency(numericPrice)

  const visualThemeClass =
    product.idServicio % 2 === 0 ? 'ml-visual-dark' : 'ml-visual-blue'
  const legendText = product.legend?.trim() ?? ''

  return (
    <article className="product-card ml-promo-card">
      <div className="ml-card-content">
        <span className="product-category ml-card-eyebrow">{product.servicio}</span>
        <h3 className="product-title ml-card-title">{product.producto}</h3>
        <p className="product-price ml-card-price">{priceLabel}</p>
        {legendText && (
          <p className="product-card-legend" title={legendText}>
            {legendText}
          </p>
        )}

        <div className="product-actions ml-card-actions">
          <Link
            to={`/checkout/${product.idProducto}`}
            state={{ product }}
            className="btn-primary ml-btn-buy"
          >
            Comprar
          </Link>
          <Link
            to={`/catalogo/${product.idProducto}`}
            state={{ product }}
            className="btn-secondary ml-btn-detail"
          >
            Ver detalle
          </Link>
        </div>
      </div>

      <div className={`ml-card-visual ${visualThemeClass}`}>
        <div className="ml-visual-badge">{product.servicio}</div>
        <img
          src="/favicon.svg"
          alt={`Icono del producto ${product.producto}`}
          className="product-image ml-card-image"
          width={76}
          height={76}
        />
      </div>
    </article>
  )
}
