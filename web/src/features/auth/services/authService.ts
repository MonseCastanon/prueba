import { axiosClient } from '../../../core/api/axiosClient'
import type { ApiResponse } from '../../../core/types/apiResponse'
import type {
  AuthTokenResponse,
  ClienteRegistradoResponse,
  ClienteRegistroPayload,
  LoginCredentials,
  PreAuthResponse,
  ReenvioOtpPayload,
  VerificacionOtpPayload,
} from '../types/authTypes'

export const authService = {
  async login(credentials: LoginCredentials): Promise<PreAuthResponse> {
    const response = await axiosClient.post<PreAuthResponse>('/auth/login', credentials)
    return response.data
  },

  async forceCloseAndLogin(credentials: LoginCredentials): Promise<PreAuthResponse> {
    const response = await axiosClient.post<PreAuthResponse>(
      '/auth/forzar-cierre-sesion',
      credentials,
    )
    return response.data
  },

  async verifyOtp(payload: VerificacionOtpPayload): Promise<AuthTokenResponse> {
    const response = await axiosClient.post<AuthTokenResponse>('/auth/2fa/validar', payload)
    return response.data
  },

  async resendOtp(payload: ReenvioOtpPayload): Promise<void> {
    await axiosClient.post('/auth/2fa/reenviar', payload)
  },

  async logout(): Promise<void> {
    await axiosClient.post('/auth/logout')
  },

  async registerClient(
    payload: ClienteRegistroPayload,
  ): Promise<ApiResponse<ClienteRegistradoResponse>> {
    const response = await axiosClient.post<ApiResponse<ClienteRegistradoResponse>>(
      '/clientes',
      payload,
    )
    return response.data
  },

  async fetchAuthenticatedProfile(): Promise<ClienteRegistradoResponse | null> {
    const response = await axiosClient.post<ApiResponse<ClienteRegistradoResponse[]>>(
      '/clientes/consulta',
      {},
    )
    return response.data?.datos?.[0] ?? null
  },
}
