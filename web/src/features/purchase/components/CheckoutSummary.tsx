import { formatCurrency } from '../../../shared/utils/formatters'
import type { CatalogProduct } from '../../catalog/services/catalogService'

interface CheckoutSummaryProps {
  readonly product: CatalogProduct
  readonly monto: number
  readonly referencia: string
  readonly numeroCuenta: string
}

export function CheckoutSummary({
  product,
  monto,
  referencia,
  numeroCuenta,
}: CheckoutSummaryProps) {
  return (
    <section className="checkout-summary" aria-label="Resumen de la operación">
      <h2>Resumen de Compra</h2>
      <dl className="summary-list">
        <div>
          <dt>Producto:</dt>
          <dd>{product.producto}</dd>
        </div>
        <div>
          <dt>Servicio:</dt>
          <dd>{product.servicio}</dd>
        </div>
        <div>
          <dt>Referencia / Destino:</dt>
          <dd>{referencia || '—'}</dd>
        </div>
        <div>
          <dt>Cuenta de cargo:</dt>
          <dd>{numeroCuenta || '—'}</dd>
        </div>
        <div>
          <dt>Total a pagar:</dt>
          <dd className="summary-total">{formatCurrency(monto)}</dd>
        </div>
      </dl>
    </section>
  )
}
