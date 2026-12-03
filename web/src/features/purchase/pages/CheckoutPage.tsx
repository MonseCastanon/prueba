import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { ErrorAlert } from '../../../shared/components/ErrorAlert'
import { LoadingSpinner } from '../../../shared/components/LoadingSpinner'
import { formatCurrency, formatDateTime } from '../../../shared/utils/formatters'
import { useCatalog } from '../../catalog/hooks/useCatalog'
import type { CatalogProduct } from '../../catalog/services/catalogService'
import { profileService } from '../../profile/services/profileService'
import { CheckoutSummary } from '../components/CheckoutSummary'
import { PinModal } from '../components/PinModal'
import { ResultStatusBadge } from '../components/ResultStatusBadge'
import { usePurchase } from '../hooks/usePurchase'

interface LocationState {
  readonly product?: CatalogProduct
}

const CUENTA_REGEX = /^\d{10,20}$/
const PHONE_REGEX = /^\d{10}$/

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

  const [numeroCuenta, setNumeroCuenta] = useState('9080123456789012')
  const [referencia, setReferencia] = useState('')
  const [customMonto, setCustomMonto] = useState(
    isFixedPrice ? defaultPrice.toFixed(2) : '100.00',
  )
  const [formError, setFormError] = useState<string | null>(null)
  const [invalidField, setInvalidField] = useState<
    'numeroCuenta' | 'referencia' | 'monto' | null
  >(null)
  const [pinModalOpen, setPinModalOpen] = useState(false)
  const [dismissedReceiptId, setDismissedReceiptId] = useState<string | null>(null)
  const receiptEmailModalOpen =
    Boolean(result) && dismissedReceiptId !== result?.idDocumento

  useEffect(() => {
    let active = true
    const loadAccount = async () => {
      try {
        const profile = await profileService.getAuthenticatedProfile()
        if (active && profile?.cuentas?.length) {
          const activeAcc =
            profile.cuentas.find((c) => c.activa || c.estatus === 'ACTIVA') ??
            profile.cuentas[0]
          if (activeAcc?.numeroCuenta) {
            setNumeroCuenta(activeAcc.numeroCuenta.trim())
            return
          }
        }
      } catch {
        // Reintenta mediante /cuentas/consulta
      }
      try {
        const cuentas = await profileService.getAuthenticatedAccounts()
        if (active && cuentas.length > 0) {
          const activeAcc =
            cuentas.find((c) => c.activa || c.estatus === 'ACTIVA') ?? cuentas[0]
          if (activeAcc?.numeroCuenta) {
            setNumeroCuenta(activeAcc.numeroCuenta.trim())
          }
        }
      } catch {
        // Conserva el número de cuenta actual si no hay respuesta
      }
    }
    void loadAccount()
    return () => {
      active = false
    }
  }, [])

  if (catalogLoading && !product) {
    return (
      <div className="checkout-page" aria-busy="true" data-testid="checkout-skeleton">
        <div className="checkout-layout">
          <div className="checkout-form">
            <div className="checkout-brick">
              <span className="skeleton-block" style={{ width: '45%', height: '1.1rem', marginBottom: '0.75rem' }} />
              <span className="skeleton-block" style={{ width: '100%', height: '2.5rem' }} />
            </div>
            <div className="checkout-brick">
              <span className="skeleton-block" style={{ width: '55%', height: '1.1rem', marginBottom: '0.75rem' }} />
              <span className="skeleton-block" style={{ width: '100%', height: '2.5rem' }} />
            </div>
          </div>
          <div className="checkout-summary checkout-summary-ticket" style={{ padding: '1.5rem' }}>
            <span className="skeleton-block" style={{ width: '60%', height: '1.25rem', marginBottom: '1rem' }} />
            <span className="skeleton-block" style={{ width: '100%', height: '3.5rem' }} />
          </div>
        </div>
      </div>
    )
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
      setInvalidField('numeroCuenta')
      return
    }
    if (!PHONE_REGEX.test(referencia.trim())) {
      setFormError('Ingrese un número de teléfono válido de 10 dígitos.')
      setInvalidField('referencia')
      return
    }
    if (Number.isNaN(effectiveMonto) || effectiveMonto <= 0) {
      setFormError('El monto a pagar debe ser mayor a $0.00.')
      setInvalidField('monto')
      return
    }
    setFormError(null)
    setInvalidField(null)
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
    const statusHeaderVariant =
      result.estado === 'EXITOSA'
        ? 'receipt-header-primary'
        : result.estado === 'RECHAZADA' || result.estado === 'REVERSADA'
          ? 'receipt-header-danger'
          : 'receipt-header-warning'

    const statusIconName =
      result.estado === 'EXITOSA'
        ? 'check_circle'
        : result.estado === 'RECHAZADA' || result.estado === 'REVERSADA'
          ? 'cancel'
          : 'schedule'

    const productLegend = result.legend?.trim() || product.legend?.trim() || ''

    return (
      <div className="checkout-page">
        <div className="transaction-result-card receipt-voucher">
          <div className={`receipt-status-header ${statusHeaderVariant}`}>
            <span className="material-symbols-outlined receipt-status-icon" aria-hidden="true">
              {statusIconName}
            </span>
            <h1>Resultado de la Transacción</h1>
            <ResultStatusBadge estado={result.estado} />
            <p className="result-message">{result.mensaje}</p>
          </div>

          <div className="receipt-amount-hero">
            <span className="receipt-amount-label">{product.producto}</span>
            <strong className="receipt-amount-value">
              {formatCurrency(result.monto)}
            </strong>
          </div>

          <div className="receipt-divider" aria-hidden="true" />

          <div className="receipt-body">
            <h2 className="receipt-section-title">Comprobante de Operación</h2>
            <div role="status" className="success-alert" style={{ marginBottom: '1rem' }}>
              {result.estado === 'EXITOSA'
                ? 'Se envió el comprobante de pago a tu correo electrónico.'
                : 'Se envió el comprobante de pago (En proceso) a tu correo electrónico.'}
            </div>
            <dl className="summary-list receipt-details-grid">
              <div className="receipt-detail-item">
                <dt>IDDocumento (Idempotencia):</dt>
                <dd className="receipt-mono">{result.idDocumento}</dd>
              </div>
              <div className="receipt-detail-item">
                <dt>Cuenta cargo:</dt>
                <dd className="receipt-mono">{result.numeroCuenta}</dd>
              </div>
              <div className="receipt-detail-item">
                <dt>Teléfono:</dt>
                <dd className="receipt-mono">{result.referencia}</dd>
              </div>
              <div className="receipt-detail-item">
                <dt>Monto:</dt>
                <dd>{formatCurrency(result.monto)}</dd>
              </div>
              {result.numAutorizacion && (
                <div className="receipt-detail-item highlight">
                  <dt>Folio / Autorización:</dt>
                  <dd className="receipt-folio-badge">{result.numAutorizacion}</dd>
                </div>
              )}
              <div className="receipt-detail-item">
                <dt>Fecha:</dt>
                <dd>{formatDateTime(result.fecha)}</dd>
              </div>
            </dl>

            {productLegend && (
              <div className="pdp-legend-box" style={{ marginTop: '1rem', marginBottom: '1rem' }}>
                <span className="pdp-legend-title">Leyenda del producto</span>
                <p className="detail-legend">{productLegend}</p>
              </div>
            )}

            <div className="result-actions receipt-actions">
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
              <button
                type="button"
                onClick={() => {
                  setDismissedReceiptId(null)
                  resetPurchase()
                }}
                className="btn-secondary"
              >
                Nueva operación
              </button>
            </div>
          </div>
        </div>

        {receiptEmailModalOpen && (
          <div
            className="modal-backdrop"
            role="dialog"
            aria-modal="true"
            aria-labelledby="receipt-email-modal-title"
          >
            <div className="modal-card">
              <div className="pin-modal-badge" aria-hidden="true">
                <span className="material-symbols-outlined">mark_email_read</span>
              </div>
              <h2 id="receipt-email-modal-title">Comprobante enviado al correo</h2>
              <p className="modal-subtitle">
                {result.estado === 'EXITOSA'
                  ? 'Tu comprobante de pago fue enviado correctamente a tu correo electrónico.'
                  : 'Tu comprobante de pago (En proceso) fue enviado correctamente a tu correo electrónico.'}
              </p>
              <dl className="summary-list" style={{ marginBottom: '1rem' }}>
                <div>
                  <dt>IDDocumento:</dt>
                  <dd className="receipt-mono">{result.idDocumento}</dd>
                </div>
                <div>
                  <dt>Estatus:</dt>
                  <dd>{result.estado === 'EXITOSA' ? 'EXITOSA' : 'EN PROCESO'}</dd>
                </div>
              </dl>
              {productLegend && (
                <div className="pdp-legend-box" style={{ marginBottom: '1rem' }}>
                  <span className="pdp-legend-title">Leyenda del producto</span>
                  <p className="detail-legend">{productLegend}</p>
                </div>
              )}
              <div className="modal-actions">
                <button
                  type="button"
                  onClick={() => setDismissedReceiptId(result.idDocumento)}
                  className="btn-primary"
                >
                  Aceptar
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    )
  }

  return (
    <div className="checkout-page">
      <div className="checkout-top-header">
        <div>
          <span className="checkout-step-tag">AUTORIZACIÓN BANCARIA</span>
          <h1>Confirmar Compra</h1>
          <p className="checkout-subtitle">
            Ingrese el número de teléfono a 10 dígitos y confirme el pago con su PIN de seguridad.
          </p>
        </div>
        <div className="checkout-security-pill">
          <span className="material-symbols-outlined checkout-pill-icon" aria-hidden="true">
            lock
          </span>
          <span>Transacción cifrada e idempotente</span>
        </div>
      </div>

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
          <div className="checkout-brick">
            <div className="checkout-brick-header">
              <div>
                <h2 className="checkout-brick-title">Medio de Pago</h2>
                <p className="checkout-brick-desc">
                  Cuenta bancaria de donde se realizará el cargo directo.
                </p>
              </div>
            </div>

            <div className="form-group">
              <label htmlFor="checkout-cuenta">
                Número de cuenta bancaria (10-20 dígitos)
              </label>
              <input
                id="checkout-cuenta"
                type="text"
                inputMode="numeric"
                maxLength={20}
                value={numeroCuenta}
                onChange={(e) => {
                  setNumeroCuenta(e.target.value.replace(/\D/g, ''))
                  if (invalidField === 'numeroCuenta') setInvalidField(null)
                }}
                disabled={isBusy}
                aria-invalid={invalidField === 'numeroCuenta'}
                className={invalidField === 'numeroCuenta' ? 'input-error' : undefined}
                required
              />
              <span className="field-helper-text">
                Ingrese los dígitos de su cuenta activa sin espacios.
              </span>
            </div>
          </div>

          <div className="checkout-brick">
            <div className="checkout-brick-header">
              <div>
                <h2 className="checkout-brick-title">Datos del Servicio a Pagar</h2>
                <p className="checkout-brick-desc">
                  Número de teléfono destino para aplicar su {product.producto}.
                </p>
              </div>
            </div>

            <div className="form-group">
              <label htmlFor="checkout-referencia">
                Número de teléfono (10 dígitos)
              </label>
              <input
                id="checkout-referencia"
                type="tel"
                inputMode="numeric"
                maxLength={10}
                value={referencia}
                onChange={(e) => {
                  setReferencia(e.target.value.replace(/\D/g, '').slice(0, 10))
                  if (invalidField === 'referencia') setInvalidField(null)
                }}
                placeholder="Ej. 5512345678"
                disabled={isBusy}
                aria-invalid={invalidField === 'referencia'}
                className={invalidField === 'referencia' ? 'input-error' : undefined}
                required
              />
              <span className="field-helper-text">
                Verifique que el número de teléfono a 10 dígitos sea correcto antes de autorizar.
              </span>
            </div>

            {!isFixedPrice && (
              <div className="form-group">
                <label htmlFor="checkout-monto">Monto a pagar (MXN)</label>
                <input
                  id="checkout-monto"
                  type="text"
                  inputMode="decimal"
                  value={customMonto}
                  onChange={(e) => {
                    setCustomMonto(e.target.value.replace(/[^0-9.]/g, ''))
                    if (invalidField === 'monto') setInvalidField(null)
                  }}
                  disabled={isBusy}
                  aria-invalid={invalidField === 'monto'}
                  className={invalidField === 'monto' ? 'input-error' : undefined}
                  required
                />
              </div>
            )}
          </div>

          <div className="checkout-protection-note">
            <span className="material-symbols-outlined checkout-note-icon" aria-hidden="true">
              verified_user
            </span>
            <span>
              Al continuar se solicitará su <strong>PIN transaccional</strong> para
              firmar la operación.
            </span>
          </div>

          <div className="checkout-actions">
            <button
              type="submit"
              disabled={isBusy}
              aria-busy={isBusy}
              className="btn-primary checkout-btn-pay"
            >
              {isBusy ? 'Procesando...' : 'Comprar'}
            </button>
            <Link to="/catalogo" className="btn-secondary checkout-btn-cancel">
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
