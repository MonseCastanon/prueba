import { Link } from 'react-router-dom'
import { formatCurrency } from '../../../shared/utils/formatters'
import type { CatalogProduct } from '../services/catalogService'

interface ProductCardProps {
  readonly product: CatalogProduct
}

export function ProductCard({ product }: ProductCardProps) {
  const numericPrice = Number.parseFloat(product.precio)
  const priceLabel = Number.isNaN(numericPrice) || numericPrice <= 0
    ? 'Monto variable'
    : formatCurrency(numericPrice)

  return (
    <article className="product-card">
      <img
        src="/favicon.svg"
        alt={`Icono del producto ${product.producto}`}
        className="product-image"
        width={64}
        height={64}
      />
      <div className="product-body">
        <span className="product-category">{product.servicio}</span>
        <h3 className="product-title">{product.producto}</h3>
        <p className="product-price">{priceLabel}</p>
      </div>
      <div className="product-actions">
        <Link
          to={`/catalogo/${product.idProducto}`}
          state={{ product }}
          className="btn-secondary"
        >
          Ver detalle
        </Link>
        <Link
          to={`/checkout/${product.idProducto}`}
          state={{ product }}
          className="btn-primary"
        >
          Comprar
        </Link>
      </div>
    </article>
  )
}
