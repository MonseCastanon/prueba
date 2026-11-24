export type Plataforma = 'WEB' | 'MOBILE'

export type Sexo = 'M' | 'F' | 'X'

export type EstadoCivil =
  | 'SOLTERO'
  | 'CASADO'
  | 'DIVORCIADO'
  | 'VIUDO'
  | 'UNION_LIBRE'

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
  readonly nombre?: string | null
  readonly apellidoPaterno?: string | null
}

export interface DomicilioPayload {
  readonly calle: string
  readonly numeroExterior: string
  readonly numeroInterior?: string
  readonly colonia: string
  readonly municipio: string
  readonly estado: string
  readonly codigoPostal: string
  readonly pais: string
}

export interface ClienteRegistroPayload {
  readonly nombre: string
  readonly segundoNombre?: string
  readonly apellidoPaterno: string
  readonly apellidoMaterno: string
  readonly fechaNacimiento: string
  readonly curp: string
  readonly rfc: string
  readonly sexo: Sexo
  readonly nacionalidad: string
  readonly estadoCivil: EstadoCivil
  readonly correo: string
  readonly telefonoMovil: string
  readonly telefonoAlternativo?: string
  readonly ocupacion: string
  readonly empresa: string
  readonly ingresoMensual: number
  readonly domicilio: DomicilioPayload
  readonly password: string
  readonly pin: string
}

export interface CuentaRegistradaResumen {
  readonly id: number
  readonly clienteId?: number
  readonly nombreTitular?: string
  readonly numeroCuenta: string
  readonly saldo: number
  readonly estatus: string
  readonly activa: boolean
  readonly fechaCreacion?: string
}

export interface ClienteRegistradoResponse {
  readonly id: number
  readonly nombre: string
  readonly segundoNombre?: string | null
  readonly apellidoPaterno: string
  readonly apellidoMaterno: string
  readonly fechaNacimiento?: string
  readonly curp: string
  readonly rfc: string
  readonly sexo?: Sexo | string
  readonly nacionalidad?: string
  readonly estadoCivil?: EstadoCivil | string
  readonly correo: string
  readonly telefonoMovil?: string
  readonly telefonoAlternativo?: string | null
  readonly ocupacion?: string
  readonly empresa?: string
  readonly ingresoMensual?: number
  readonly activo?: boolean
  readonly fechaCreacion?: string
  readonly cuentas: readonly CuentaRegistradaResumen[]
}
