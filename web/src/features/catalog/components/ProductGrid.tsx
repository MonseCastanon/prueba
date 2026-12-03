import type { CatalogProduct } from '../services/catalogService'
import { ProductCard } from './ProductCard'

interface ProductGridProps {
  readonly products: CatalogProduct[]
}

export function ProductGrid({ products }: ProductGridProps) {
  if (products.length === 0) {
    return (
      <div className="empty-state">
        <p>No se encontraron productos disponibles con los criterios seleccionados.</p>
      </div>
    )
  }

  return (
    <div className="product-grid">
      {products.map((product) => (
        <ProductCard key={product.idProducto} product={product} />
      ))}
    </div>
  )
}
