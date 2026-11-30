export interface ApiResponse<T> {
  readonly timestamp: string
  readonly status: number
  readonly mensaje: string
  readonly datos: T
}

export interface ErrorResponsePayload {
  readonly timestamp?: string
  readonly status?: number
  readonly error?: string
  readonly mensaje?: string
  readonly detalles?: Record<string, string>
}
