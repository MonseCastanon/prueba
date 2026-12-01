import { axiosClient } from '../../../core/api/axiosClient'
import type { ApiResponse } from '../../../core/types/apiResponse'
import type {
  ClienteRegistradoResponse,
  CuentaRegistradaResumen,
  EstadoCivil,
} from '../../auth/types/authTypes'

export interface ClientePatchEditableInput {
  readonly id: number
  readonly correo: string
  readonly telefonoMovil: string
  readonly telefonoAlternativo?: string
  readonly estadoCivil: EstadoCivil
  readonly ocupacion: string
  readonly empresa: string
  readonly ingresoMensual: number
}

export interface ClientePatchRequestPayload {
  readonly id: number
  readonly correo: string
  readonly telefonoMovil: string
  readonly telefonoAlternativo?: string
  readonly estadoCivil: EstadoCivil
  readonly ocupacion: string
  readonly empresa: string
  readonly ingresoMensual: number
}

export function buildSafeClientePatchPayload(
  input: ClientePatchEditableInput,
): ClientePatchRequestPayload {
  const cleanTelAlt = input.telefonoAlternativo?.trim() ?? ''
  return {
    id: input.id,
    correo: input.correo.trim().toLowerCase(),
    telefonoMovil: input.telefonoMovil.trim(),
    ...(cleanTelAlt !== '' ? { telefonoAlternativo: cleanTelAlt } : {}),
    estadoCivil: input.estadoCivil,
    ocupacion: input.ocupacion.trim(),
    empresa: input.empresa.trim(),
    ingresoMensual: input.ingresoMensual,
  }
}

export const profileService = {
  async getAuthenticatedProfile(): Promise<ClienteRegistradoResponse | null> {
    const response = await axiosClient.post<ApiResponse<ClienteRegistradoResponse[]>>(
      '/clientes/consulta',
      {},
    )
    return response.data?.datos?.[0] ?? null
  },

  async getAuthenticatedAccounts(): Promise<readonly CuentaRegistradaResumen[]> {
    const response = await axiosClient.post<ApiResponse<CuentaRegistradaResumen[]>>(
      '/cuentas/consulta',
      {},
    )
    return response.data?.datos ?? []
  },

  async patchProfile(
    input: ClientePatchEditableInput,
  ): Promise<ClienteRegistradoResponse> {
    const safePayload = buildSafeClientePatchPayload(input)
    const response = await axiosClient.patch<ApiResponse<ClienteRegistradoResponse>>(
      '/clientes',
      safePayload,
    )
    return response.data.datos
  },
}
