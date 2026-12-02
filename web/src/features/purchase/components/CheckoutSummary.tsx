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
  const maskedAccount =
    numeroCuenta.trim().length >= 4
      ? `•••• ${numeroCuenta.trim().slice(-4)}`
      : numeroCuenta || '—'
  const legendText = product.legend?.trim() ?? ''

  return (
    <section
      className="checkout-summary checkout-summary-ticket"
      aria-label="Resumen de la operación"
    >
      <div className="summary-ticket-header">
        <span className="summary-ticket-eyebrow">DETALLE DEL CARGO</span>
        <h2>Resumen de Compra</h2>
      </div>

      <div className="summary-product-preview">
        <img
          src="/favicon.svg"
          alt=""
          aria-hidden="true"
          width={44}
          height={44}
          className="summary-product-icon"
        />
        <div>
          <span className="summary-product-cat">{product.servicio}</span>
          <strong className="summary-product-name">{product.producto}</strong>
        </div>
      </div>

      <dl className="summary-list summary-ticket-list">
        <div className="summary-row">
          <dt>Producto:</dt>
          <dd>{product.producto}</dd>
        </div>
        <div className="summary-row">
          <dt>Servicio:</dt>
          <dd>{product.servicio}</dd>
        </div>
        <div className="summary-row">
          <dt>Número de teléfono:</dt>
          <dd className="summary-mono">{referencia || '—'}</dd>
        </div>
        <div className="summary-row">
          <dt>Cuenta de cargo:</dt>
          <dd className="summary-mono" title={numeroCuenta}>
            {maskedAccount}
          </dd>
        </div>
        <div className="summary-row">
          <dt>Comisión por operación:</dt>
          <dd className="summary-free-tag">Sin costo ($0.00)</dd>
        </div>
        <div className="summary-total-row">
          <dt>Total a pagar:</dt>
          <dd className="summary-total">{formatCurrency(monto)}</dd>
        </div>
      </dl>

      {legendText && (
        <div className="pdp-legend-box" style={{ marginTop: '1rem' }}>
          <span className="pdp-legend-title">Leyenda del producto</span>
          <p className="detail-legend">{legendText}</p>
        </div>
      )}

      <div className="summary-ticket-footer">
        <span className="material-symbols-outlined summary-footer-icon" aria-hidden="true">
          verified
        </span>
        <span>Acreditación inmediata tras validar su PIN</span>
      </div>
    </section>
  )
}
