import { axiosClient } from '../../../core/api/axiosClient'
import type { ApiResponse } from '../../../core/types/apiResponse'

export interface EstadoCatalogoItem {
  readonly cve_ent: string
  readonly clave: string
  readonly nombre: string
}

export interface EstadoMunicipiosResponse {
  readonly estado: string
  readonly totalMunicipios: number
  readonly municipios: readonly string[]
}

export interface CodigoPostalCatalogoItem {
  readonly id: number
  readonly codigoPostal: string
  readonly municipioAlcaldia: string
  readonly colonia: string
  readonly estadoNombre: string | null
  readonly activo: boolean
}

export const FALLBACK_ESTADOS_MEXICO: readonly string[] = [
  'Aguascalientes',
  'Baja California',
  'Baja California Sur',
  'Campeche',
  'Chiapas',
  'Chihuahua',
  'Ciudad de México',
  'Coahuila',
  'Colima',
  'Durango',
  'Estado de México',
  'Guanajuato',
  'Guerrero',
  'Hidalgo',
  'Jalisco',
  'Michoacán',
  'Morelos',
  'Nayarit',
  'Nuevo León',
  'Oaxaca',
  'Puebla',
  'Querétaro',
  'Quintana Roo',
  'San Luis Potosí',
  'Sinaloa',
  'Sonora',
  'Tabasco',
  'Tamaulipas',
  'Tlaxcala',
  'Veracruz',
  'Yucatán',
  'Zacatecas',
]

export const FALLBACK_MUNICIPIOS_POR_ESTADO: Readonly<Record<string, readonly string[]>> = {
  'Ciudad de México': [
    'Álvaro Obregón',
    'Azcapotzalco',
    'Benito Juárez',
    'Coyoacán',
    'Cuajimalpa de Morelos',
    'Cuauhtémoc',
    'Gustavo A. Madero',
    'Iztacalco',
    'Iztapalapa',
    'La Magdalena Contreras',
    'Miguel Hidalgo',
    'Milpa Alta',
    'Tláhuac',
    'Tlalpan',
    'Venustiano Carranza',
    'Xochimilco',
  ],
  'Estado de México': [
    'Atizapán de Zaragoza',
    'Cuautitlán Izcalli',
    'Ecatepec de Morelos',
    'Huixquilucan',
    'Metepec',
    'Naucalpan de Juárez',
    'Nezahualcóyotl',
    'Tlalnepantla de Baz',
    'Toluca',
  ],
  Jalisco: [
    'Guadalajara',
    'Puerto Vallarta',
    'San Pedro Tlaquepaque',
    'Tlajomulco de Zúñiga',
    'Tonalá',
    'Zapopan',
  ],
  'Nuevo León': [
    'Apodaca',
    'General Escobedo',
    'Guadalupe',
    'Monterrey',
    'San Nicolás de los Garza',
    'San Pedro Garza García',
    'Santa Catarina',
  ],
}

export const CATALOGO_OCUPACIONES_SINCO: readonly string[] = [
  'Administrador de Empresas',
  'Abogado / Asesor Jurídico',
  'Analista Financiero',
  'Arquitecto',
  'Arquitecto de Software',
  'Comerciante / Ventas',
  'Consultor de Negocios',
  'Contador Público',
  'Científico de Datos',
  'Diseñador Gráfico / UX UI',
  'Docente / Profesor Universitario',
  'Economista',
  'Empresario / Emprendedor',
  'Enfermero(a)',
  'Especialista en Ciberseguridad',
  'Especialista en Marketing Digital',
  'Especialista en Recursos Humanos',
  'Funcionario Público',
  'Gerente de Operaciones',
  'Gerente de Proyectos',
  'Ingeniero Civil',
  'Ingeniero de Software',
  'Ingeniero Electrónico',
  'Ingeniero Industrial',
  'Ingeniero Mecánico',
  'Ingeniero en Sistemas Computacionales',
  'Investigador Académico',
  'Médico Cirujano / Especialista',
  'Odontólogo',
  'Psicólogo',
  'Químico Farmacéutico Biólogo',
  'Trabajador Independiente / Freelance',
]

export const CATALOGO_VIALIDADES_SUGERIDAS: readonly string[] = [
  'Av. Insurgentes Sur',
  'Av. Insurgentes Norte',
  'Av. Paseo de la Reforma',
  'Av. Universidad',
  'Av. Revolución',
  'Av. Chapultepec',
  'Av. División del Norte',
  'Av. Constituyentes',
  'Av. Patriotismo',
  'Av. Lázaro Cárdenas',
  'Av. Vallarta',
  'Av. Adolfo López Mateos',
  'Av. Juárez',
  'Av. Hidalgo',
  'Av. Morelos',
  'Av. Independencia',
  'Av. 16 de Septiembre',
  'Av. 5 de Mayo',
  'Av. 20 de Noviembre',
  'Av. Madero',
  'Av. Benito Juárez',
  'Av. Álvaro Obregón',
  'Av. Cuauhtémoc',
  'Av. Coyoacán',
  'Av. Miguel Ángel de Quevedo',
  'Av. Félix Cuevas',
  'Av. Xola',
  'Av. Viaducto Miguel Alemán',
  'Av. Río Churubusco',
  'Av. Río Mixcoac',
  'Av. Periférico Sur',
  'Av. Periférico Norte',
  'Av. Constitución',
  'Av. Garza Sada',
  'Av. Paseo de los Leones',
  'Av. Las Américas',
  'Av. Patria',
  'Av. López Portillo',
  'Calz. de Tlalpan',
  'Calz. Ignacio Zaragoza',
  'Calz. México-Tacuba',
  'Calz. de Guadalupe',
  'Blvd. Manuel Ávila Camacho',
  'Blvd. Adolfo López Mateos',
  'Blvd. Adolfo Ruiz Cortines',
  'Blvd. Bernardo Quintana',
  'Blvd. Díaz Ordaz',
  'Blvd. Miguel Alemán',
  'Calle Francisco I. Madero',
  'Calle Miguel Hidalgo',
  'Calle Benito Juárez',
  'Calle Morelos',
  'Calle Independencia',
  'Calle Ignacio Allende',
  'Calle Mariano Matamoros',
  'Calle Vicente Guerrero',
  'Calle Emiliano Zapata',
  'Calle Francisco Villa',
  'Calle Venustiano Carranza',
  'Calle Ignacio Zaragoza',
  'Calle Melchor Ocampo',
  'Calle José María Pino Suárez',
  'Calle Niños Héroes',
  'Calle Reforma',
  'Calle Libertad',
  'Calle Progreso',
  'Calle Aldama',
  'Calle Abasolo',
  'Calle Galeana',
  'Calle Rayón',
]

export const onboardingCatalogService = {
  async getEstadosMexico(): Promise<string[]> {
    try {
      const response = await axiosClient.get<ApiResponse<EstadoCatalogoItem[]>>(
        '/catalogos/estados',
      )
      const list = response.data?.datos ?? []
      if (list.length > 0) {
        return list.map((item) => item.nombre.trim()).filter((n) => n !== '')
      }
      return [...FALLBACK_ESTADOS_MEXICO]
    } catch {
      return [...FALLBACK_ESTADOS_MEXICO]
    }
  },

  async getMunicipiosPorEstado(estado: string): Promise<string[]> {
    const cleanEstado = estado.trim()
    if (!cleanEstado) {
      return []
    }
    try {
      const response = await axiosClient.post<ApiResponse<EstadoMunicipiosResponse>>(
        '/catalogos/estados/municipios',
        { estado: cleanEstado },
      )
      const list = response.data?.datos?.municipios ?? []
      if (list.length > 0) {
        return [...list]
      }
    } catch {
      // Fallback local si el servicio externo o estado no responde
    }
    const fallbackMatch = Object.entries(FALLBACK_MUNICIPIOS_POR_ESTADO).find(
      ([key]) => key.toLowerCase() === cleanEstado.toLowerCase(),
    )
    return fallbackMatch ? [...fallbackMatch[1]] : []
  },

  async getInfoPorCodigoPostal(
    codigoPostal: string,
  ): Promise<CodigoPostalCatalogoItem[]> {
    const cleanCp = codigoPostal.trim()
    if (!/^\d{5}$/.test(cleanCp)) {
      return []
    }
    try {
      const response = await axiosClient.post<ApiResponse<CodigoPostalCatalogoItem[]>>(
        '/catalogos/codigo-postal',
        { codigoPostal: cleanCp },
      )
      return response.data?.datos ?? []
    } catch {
      return []
    }
  },

  async getOcupacionesCatalogo(): Promise<string[]> {
    return [...CATALOGO_OCUPACIONES_SINCO]
  },

  async getCallesCatalogo(filtro?: {
    readonly codigoPostal?: string
    readonly colonia?: string
    readonly municipio?: string
    readonly estado?: string
  }): Promise<string[]> {
    try {
      const response = await axiosClient.post<ApiResponse<string[]>>(
        '/catalogos/calles',
        filtro ?? {},
      )
      const list = response.data?.datos ?? []
      if (list.length > 0) {
        return [...list]
      }
    } catch {
      // Fallback local si el endpoint de calles no responde
    }
    return [...CATALOGO_VIALIDADES_SUGERIDAS]
  },
}
