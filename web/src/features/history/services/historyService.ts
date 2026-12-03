import { axiosClient } from '../../../core/api/axiosClient'
import type { ApiResponse } from '../../../core/types/apiResponse'

export interface HistorialCompraItem {
  readonly idTransaccion: string
  readonly referenciaEnmascarada: string
  readonly monto: number
  readonly fechaEnvio: string
  readonly autorizacionProveedor: string | null
  readonly idProducto: number
  readonly descripcionProducto: string
  readonly estado?: string
  readonly legend?: string | null
}

export interface HistorialPaginaResponse {
  readonly contenido: HistorialCompraItem[]
  readonly pagina: number
  readonly tamano: number
  readonly totalElementos: number
  readonly totalPaginas: number
}

export const historyService = {
  async getSuccessfulPurchases(page = 0, size = 10): Promise<HistorialPaginaResponse> {
    const response = await axiosClient.get<ApiResponse<HistorialPaginaResponse>>(
      '/api/v1/historial/compras',
      {
        params: { page, size },
      },
    )
    return response.data.datos
  },
}
