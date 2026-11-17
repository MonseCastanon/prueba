import { useState, type FormEvent } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { LoadingSpinner } from '../../../shared/components/LoadingSpinner'
import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters'
import { useCatalog } from '../../catalog/hooks/useCatalog'
import type { CatalogProduct } from '../../catalog/services/catalogService'
import { CheckoutSummary } from '../components/CheckoutSummary'
import { PinModal } from '../components/PinModal'
import { ResultStatusBadge } from '../components/ResultStatusBadge'
import { usePurchase } from '../hooks/usePurchase'

interface LocationState {
  readonly product?: CatalogProduct
}

const CUENTA_REGEX = /^\d{10,20}$/

export function CheckoutPage() {
  const { idProducto } = useParams<{ idProducto: string }>()
  const location = useLocation()
  const state = location.state as LocationState | null
  const { findById, loading: catalogLoading } = useCatalog()
  const {
    status,
    isBusy,
    result,
    error,
    currentIdDocumento,
    executePurchase,
    verifyStatus,
    resetPurchase,
  } = usePurchase()

  const numericId = Number(idProducto)
  const product = state?.product ?? findById(numericId)

  const defaultPrice = product ? Number.parseFloat(product.precio) : 0
  const isFixedPrice = !Number.isNaN(defaultPrice) && defaultPrice > 0

  const [numeroCuenta, setNumeroCuenta] = useState('9080512384')
  const [referencia, setReferencia] = useState('')
  const [customMonto, setCustomMonto] = useState(
    isFixedPrice ? defaultPrice.toFixed(2) : '100.00',
  )
  const [formError, setFormError] = useState<string | null>(null)
  const [pinModalOpen, setPinModalOpen] = useState(false)

  if (catalogLoading && !product) {
    return <LoadingSpinner label="Cargando información del producto..." />
  }

  if (!product) {
    return (
      <div className="checkout-page">
        <ErrorAlert message="No se encontró el producto para procesar la compra." />
        <Link to="/catalogo" className="btn-secondary">
          Volver al catálogo
        </Link>
      </div>
    )
  }

  const effectiveMonto = isFixedPrice ? defaultPrice : Number.parseFloat(customMonto)

  const handleOpenPinModal = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    if (isBusy) {
      return
    }
    if (!CUENTA_REGEX.test(numeroCuenta.trim())) {
      setFormError('El número de cuenta debe tener entre 10 y 20 dígitos.')
      return
    }
    if (referencia.trim().length < 4) {
      setFormError('Ingrese una referencia o número telefónico válido.')
      return
    }
    if (Number.isNaN(effectiveMonto) || effectiveMonto <= 0) {
      setFormError('El monto a pagar debe ser mayor a $0.00.')
      return
    }
    setFormError(null)
    setPinModalOpen(true)
  }

  const handleConfirmPin = async (pin: string) => {
    const res = await executePurchase({
      numeroCuenta,
      idServicio: product.idServicio,
      idProducto: product.idProducto,
      referencia,
      monto: effectiveMonto,
      pin,
    })
    if (res || status !== 'IDLE') {
      setPinModalOpen(false)
    }
  }

  if (result) {
    return (
      <div className="checkout-page">
        <div className="transaction-result-card">
          <h1>Resultado de la Transacción</h1>
          <ResultStatusBadge estado={result.estado} />
          <p className="result-message">{result.mensaje}</p>
          <dl className="summary-list">
            <div>
              <dt>IDDocumento (Idempotencia):</dt>
              <dd>{result.idDocumento}</dd>
            </div>
            <div>
              <dt>Cuenta cargo:</dt>
              <dd>{result.numeroCuenta}</dd>
            </div>
            <div>
              <dt>Referencia:</dt>
              <dd>{result.referencia}</dd>
            </div>
            <div>
              <dt>Monto:</dt>
              <dd>{formatCurrency(result.monto)}</dd>
            </div>
            {result.numAutorizacion && (
              <div>
                <dt>Folio / Autorización:</dt>
                <dd>{result.numAutorizacion}</dd>
              </div>
            )}
            <div>
              <dt>Fecha:</dt>
              <dd>{formatDateTime(result.fecha)}</dd>
            </div>
          </dl>
          <div className="result-actions">
            {(result.estado === 'PENDIENTE' || result.estado === 'INCIERTA') && (
              <button
                type="button"
                onClick={() => void verifyStatus(result.idDocumento, numeroCuenta)}
                disabled={isBusy}
                aria-busy={isBusy}
                className="btn-secondary"
              >
                Consultar estatus nuevamente
              </button>
            )}
            <Link to="/historial" className="btn-primary">
              Ir a mi historial
            </Link>
            <button type="button" onClick={resetPurchase} className="btn-secondary">
              Nueva operación
            </button>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="checkout-page">
      <h1>Confirmar Compra</h1>

      {status === 'VERIFYING' && (
        <LoadingSpinner label="Verificando transacción con el servidor..." />
      )}

      <ErrorAlert message={formError ?? error} />

      {currentIdDocumento && status === 'ERROR' && (
        <div className="recovery-box">
          <p>
            Clave de operación generada: <strong>{currentIdDocumento}</strong>
          </p>
          <button
            type="button"
            onClick={() => void verifyStatus(currentIdDocumento, numeroCuenta)}
            disabled={isBusy}
            className="btn-secondary"
          >
            Consultar estatus de la transacción
          </button>
        </div>
      )}

      <div className="checkout-layout">
        <form onSubmit={handleOpenPinModal} noValidate className="checkout-form">
          <div className="form-group">
            <label htmlFor="checkout-cuenta">Número de cuenta bancaria (10-20 dígitos)</label>
            <input
              id="checkout-cuenta"
              type="text"
              inputMode="numeric"
              value={numeroCuenta}
              onChange={(e) => setNumeroCuenta(e.target.value.replace(/\D/g, ''))}
              disabled={isBusy}
              required
            />
          </div>

          <div className="form-group">
            <label htmlFor="checkout-referencia">
              Referencia o número telefónico ({product.tipoReferencia ?? 'Obligatorio'})
            </label>
            <input
              id="checkout-referencia"
              type="text"
              value={referencia}
              onChange={(e) => setReferencia(e.target.value)}
              placeholder="Ej. 5512345678"
              disabled={isBusy}
              required
            />
          </div>

          {!isFixedPrice && (
            <div className="form-group">
              <label htmlFor="checkout-monto">Monto a pagar (MXN)</label>
              <input
                id="checkout-monto"
                type="number"
                step="0.01"
                min="1"
                value={customMonto}
                onChange={(e) => setCustomMonto(e.target.value)}
                disabled={isBusy}
                required
              />
            </div>
          )}

          <div className="checkout-actions">
            <button
              type="submit"
              disabled={isBusy}
              aria-busy={isBusy}
              className="btn-primary"
            >
              {isBusy ? 'Procesando...' : 'Comprar'}
            </button>
            <Link to="/catalogo" className="btn-secondary">
              Cancelar
            </Link>
          </div>
        </form>

        <CheckoutSummary
          product={product}
          monto={Number.isNaN(effectiveMonto) ? 0 : effectiveMonto}
          referencia={referencia}
          numeroCuenta={numeroCuenta}
        />
      </div>

      <PinModal
        open={pinModalOpen}
        isBusy={isBusy}
        onConfirmPin={handleConfirmPin}
        onCancel={() => setPinModalOpen(false)}
      />
    </div>
  )
}
