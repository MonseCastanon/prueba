export type Plataforma = 'WEB' | 'MOBILE'

export interface LoginCredentials {
  readonly correo: string
  readonly password: string
  readonly plataforma: Plataforma
}

export interface PreAuthResponse {
  readonly preAuthToken: string
  readonly expiresIn: number
  readonly mensaje: string
}

export interface SesionConflictoResponse {
  readonly plataforma: Plataforma
  readonly fecha: string
  readonly mensaje: string
}

export interface VerificacionOtpPayload {
  readonly preAuthToken: string
  readonly codigo: string
}

export interface ReenvioOtpPayload {
  readonly preAuthToken: string
}

export interface AuthTokenResponse {
  readonly token: string
  readonly tokenType: string
  readonly expiresIn: number
  readonly correo: string
  readonly rol: string
  readonly clienteId: number | null
  readonly plataforma: Plataforma
}
