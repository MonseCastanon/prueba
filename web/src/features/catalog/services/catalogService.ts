import { axiosClient } from '../../../core/api/axiosClient'

export interface CatalogProduct {
  readonly id?: string
  readonly idProducto: number
  readonly producto: string
  readonly idServicio: number
  readonly servicio: string
  readonly idCatTipoServicio?: number
  readonly tipoFront?: number
  readonly tipoReferencia?: string
  readonly precio: string
  readonly hasDigitoVerificador?: boolean
  readonly showAyuda?: boolean
  readonly legend?: string
  readonly activo?: boolean
}

export interface CatProductoApiResponse {
  readonly codigo: number
  readonly mensaje: string
  readonly claveEstado: string
  readonly totalRegistros: number
  readonly productos?: CatalogProduct[]
}

let cachedProducts: CatalogProduct[] | null = null

export const catalogService = {
  async getCatalog(forceRefresh = false): Promise<CatalogProduct[]> {
    if (!forceRefresh && cachedProducts !== null) {
      return cachedProducts
    }
    const response = await axiosClient.get<CatProductoApiResponse>('/api/v1/productos/catalogo')
    const list = response.data.productos ?? []
    cachedProducts = list
    return list
  },

  clearCache(): void {
    cachedProducts = null
  },
}
