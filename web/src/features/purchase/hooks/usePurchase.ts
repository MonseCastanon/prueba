import { useCallback, useRef, useState } from 'react'
import axios from 'axios'
import { classifyError } from '../../../core/api/errorClassifier'
import type { ApiResponse } from '../../../core/types/apiResponse'
import {
  purchaseService,
  type PagoServicioRequest,
  type PagoServicioResponse,
} from '../services/purchaseService'

export type PurchaseStatus = 'IDLE' | 'PROCESSING' | 'VERIFYING' | 'COMPLETED' | 'ERROR'

export interface ExecutePurchaseInput {
  readonly numeroCuenta: string
  readonly idServicio: number
  readonly idProducto: number
  readonly referencia: string
  readonly monto: number
  readonly pin: string
}

export interface UsePurchaseReturn {
  readonly status: PurchaseStatus
  readonly isBusy: boolean
  readonly result: PagoServicioResponse | null
  readonly error: string | null
  readonly currentIdDocumento: string | null
  readonly executePurchase: (input: ExecutePurchaseInput) => Promise<PagoServicioResponse | null>
  readonly verifyStatus: (idDocumento?: string, numeroCuenta?: string) => Promise<void>
  readonly resetPurchase: () => void
}

function generateIdempotencyKey(): string {
  const now = new Date()
  const yyyy = String(now.getFullYear())
  const mm = String(now.getMonth() + 1).padStart(2, '0')
  const dd = String(now.getDate()).padStart(2, '0')

  const bytes = new Uint8Array(4)
  if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') {
    crypto.getRandomValues(bytes)
  } else {
    const seed = Date.now()
    bytes[0] = (seed >>> 24) & 0xff
    bytes[1] = (seed >>> 16) & 0xff
    bytes[2] = (seed >>> 8) & 0xff
    bytes[3] = seed & 0xff
  }
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0'))
    .join('')
    .toUpperCase()
  return `DOC-${yyyy}${mm}${dd}-${hex}`
}

function buildOperationSignature(input: ExecutePurchaseInput): string {
  return [
    input.numeroCuenta.trim(),
    input.idServicio,
    input.idProducto,
    input.referencia.trim(),
    Number(input.monto).toFixed(2),
  ].join('|')
}

export function usePurchase(): UsePurchaseReturn {
  const [status, setStatus] = useState<PurchaseStatus>('IDLE')
  const [result, setResult] = useState<PagoServicioResponse | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [currentIdDocumento, setCurrentIdDocumento] = useState<string | null>(null)

  const inFlightLockRef = useRef(false)
  const lastOperationRef = useRef<{ signature: string; idDocumento: string } | null>(null)

  const verifyStatus = useCallback(
    async (idDocumentoParam?: string, numeroCuenta?: string): Promise<void> => {
      const targetDoc = idDocumentoParam ?? currentIdDocumento
      if (!targetDoc) {
        return
      }
      setStatus('VERIFYING')
      setError(null)
      try {
        const verified = await purchaseService.verifyTransactionStatus({
          idDocumento: targetDoc,
          numeroCuenta,
        })
        setResult(verified)
        setStatus('COMPLETED')
      } catch (err: unknown) {
        const classified = classifyError(err)
        setError(classified.message)
        setStatus('ERROR')
      }
    },
    [currentIdDocumento],
  )

  const executePurchase = useCallback(
    async (input: ExecutePurchaseInput): Promise<PagoServicioResponse | null> => {
      if (inFlightLockRef.current) {
        return null
      }
      inFlightLockRef.current = true
      setStatus('PROCESSING')
      setError(null)
      setResult(null)

      const signature = buildOperationSignature(input)
      const idDocumento =
        lastOperationRef.current && lastOperationRef.current.signature === signature
          ? lastOperationRef.current.idDocumento
          : generateIdempotencyKey()
      lastOperationRef.current = { signature, idDocumento }
      setCurrentIdDocumento(idDocumento)

      const payload: PagoServicioRequest = {
        numeroCuenta: input.numeroCuenta.trim(),
        idServicio: input.idServicio,
        idProducto: input.idProducto,
        idDocumento,
        referencia: input.referencia.trim(),
        monto: input.monto,
        pin: input.pin.trim(),
      }

      try {
        const response = await purchaseService.executePurchase(payload)
        setResult(response)
        setStatus('COMPLETED')
        if (response.estado === 'EXITOSA' || response.estado === 'REVERSADA' || response.estado === 'RECHAZADA') {
          lastOperationRef.current = null
        }
        return response
      } catch (err: unknown) {
        if (axios.isAxiosError(err) && err.response?.status === 422) {
          const body = err.response.data as ApiResponse<PagoServicioResponse> | undefined
          if (body?.datos) {
            setResult(body.datos)
            setStatus('COMPLETED')
            lastOperationRef.current = null
            return body.datos
          }
        }

        const classified = classifyError(err)
        if (classified.kind === 'TIMEOUT_OR_NETWORK') {
          setStatus('VERIFYING')
          try {
            const verified = await purchaseService.verifyTransactionStatus({
              idDocumento,
              numeroCuenta: payload.numeroCuenta,
            })
            setResult(verified)
            setStatus('COMPLETED')
            return verified
          } catch (verifyErr: unknown) {
            const verifyClassified = classifyError(verifyErr)
            setError(verifyClassified.message)
            setStatus('ERROR')
            return null
          }
        }

        setError(classified.message)
        setStatus('ERROR')
        return null
      } finally {
        inFlightLockRef.current = false
      }
    },
    [],
  )

  const resetPurchase = useCallback(() => {
    inFlightLockRef.current = false
    lastOperationRef.current = null
    setStatus('IDLE')
    setResult(null)
    setError(null)
    setCurrentIdDocumento(null)
  }, [])

  return {
    status,
    isBusy: status === 'PROCESSING' || status === 'VERIFYING',
    result,
    error,
    currentIdDocumento,
    executePurchase,
    verifyStatus,
    resetPurchase,
  }
}
