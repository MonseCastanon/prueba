import { axiosClient } from '../../../core/api/axiosClient'
import type { ApiResponse } from '../../../core/types/apiResponse'

export type EstadoTransaccion =
  | 'PENDIENTE'
  | 'ENVIADA'
  | 'EXITOSA'
  | 'RECHAZADA'
  | 'REVERSADA'
  | 'INCIERTA'
  | 'REVISION_MANUAL'

export interface PagoServicioRequest {
  readonly numeroCuenta: string
  readonly idServicio: number
  readonly idProducto: number
  readonly idDocumento: string
  readonly referencia: string
  readonly monto: number
  readonly pin: string
}

export interface PagoServicioConsultaRequest {
  readonly idDocumento: string
  readonly numeroCuenta?: string
}

export interface PagoServicioResponse {
  readonly idTransaccion: string
  readonly idDocumento: string
  readonly upc: string
  readonly numeroCuenta: string
  readonly idProducto: number
  readonly idServicio: number
  readonly referencia: string
  readonly monto: number
  readonly estado: EstadoTransaccion
  readonly mensaje: string
  readonly numAutorizacion?: string | null
  readonly idTx?: string | null
  readonly fecha: string
  readonly legend?: string | null
}

export const purchaseService = {
  async executePurchase(payload: PagoServicioRequest): Promise<PagoServicioResponse> {
    const response = await axiosClient.post<ApiResponse<PagoServicioResponse>>(
      '/pagos-servicios',
      payload,
    )
    return response.data.datos
  },

  async verifyTransactionStatus(
    payload: PagoServicioConsultaRequest,
  ): Promise<PagoServicioResponse> {
    const response = await axiosClient.post<ApiResponse<PagoServicioResponse>>(
      '/pagos-servicios/consulta',
      payload,
    )
    return response.data.datos
  },
}
