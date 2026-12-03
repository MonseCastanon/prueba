import { fireEvent, render, screen } from '@testing-library/react'
import {
  AxiosError,
  AxiosHeaders,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { axiosClient } from '../../src/core/api/axiosClient'
import { classifyError, type ErrorKind } from '../../src/core/api/errorClassifier'
import { AppRouter } from '../../src/core/router/AppRouter'
import { sessionStore } from '../../src/core/security/sessionStore'
import { AuthProvider } from '../../src/features/auth/context/AuthContext'
import { authService } from '../../src/features/auth/services/authService'
import { catalogService } from '../../src/features/catalog/services/catalogService'
import { historyService } from '../../src/features/history/services/historyService'
import { purchaseService } from '../../src/features/purchase/services/purchaseService'

interface BackendReply {
  readonly status: number
  readonly data?: unknown
}

type Reply = BackendReply | 'TIMEOUT'

function installBackend(handler: (config: InternalAxiosRequestConfig) => Reply): void {
  axiosClient.defaults.adapter = async (config: InternalAxiosRequestConfig) => {
    const reply = handler(config)
    if (reply === 'TIMEOUT') {
      throw new AxiosError('timeout of 30000ms exceeded', 'ECONNABORTED', config)
    }
    const response: AxiosResponse = {
      status: reply.status,
      statusText: String(reply.status),
      headers: new AxiosHeaders(),
      config,
      data: reply.data ?? {},
    }
    if (reply.status >= 400) {
      throw new AxiosError('Request failed', 'ERR_BAD_REQUEST', config, {}, response)
    }
    return response
  }
}

const CREDENCIALES = {
  correo: 'ana@empresa.com',
  password: 'Password123!',
  plataforma: 'WEB' as const,
}

interface StatusCase {
  readonly status: number
  readonly data: unknown
  readonly kind: ErrorKind
}

const STATUS_CASES: StatusCase[] = [
  { status: 400, data: { mensaje: 'Datos inválidos' }, kind: 'BAD_REQUEST' },
  { status: 401, data: { mensaje: 'Credenciales inválidas' }, kind: 'UNAUTHORIZED' },
  { status: 403, data: { mensaje: 'Acceso denegado' }, kind: 'FORBIDDEN' },
  {
    status: 409,
    data: { plataforma: 'MOBILE', fecha: '2026-01-01T10:00:00Z', mensaje: 'Sesión activa' },
    kind: 'SESSION_CONFLICT',
  },
  { status: 500, data: { mensaje: 'Error interno' }, kind: 'SERVER_ERROR' },
]

describe('Integración Web: servicios REST con respuestas de error simuladas', () => {
  beforeEach(() => {
    window.sessionStorage.clear()
    sessionStore.clearSession()
    catalogService.clearCache()
  })

  it.each(STATUS_CASES)('clasifica el HTTP $status como $kind', async ({ status, data, kind }) => {
    installBackend(() => ({ status, data }))

    const error = await authService.login(CREDENCIALES).catch((e: unknown) => e)

    expect(classifyError(error).kind).toBe(kind)
  })

  it('clasifica los timeouts de todos los servicios como TIMEOUT_OR_NETWORK', async () => {
    installBackend(() => 'TIMEOUT')

    const errores = await Promise.all([
      authService.login(CREDENCIALES).catch((e: unknown) => e),
      catalogService.getCatalog(true).catch((e: unknown) => e),
      historyService.getSuccessfulPurchases(0, 10).catch((e: unknown) => e),
      purchaseService
        .executePurchase({
          numeroCuenta: '9080123456789012',
          idServicio: 1,
          idProducto: 101,
          idDocumento: 'DOC-12345678',
          referencia: '5512345678',
          monto: 100,
          pin: '1234',
        })
        .catch((e: unknown) => e),
    ])

    for (const error of errores) {
      expect(classifyError(error).kind).toBe('TIMEOUT_OR_NETWORK')
    }
  })
})

describe('Integración Web: UI -> hooks -> servicios -> Axios con backend simulado', () => {
  beforeEach(() => {
    window.sessionStorage.clear()
    sessionStore.clearSession()
    sessionStore.consumeExpiredReason()
    catalogService.clearCache()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  const renderApp = (entry: string) =>
    render(
      <MemoryRouter initialEntries={[entry]}>
        <AuthProvider>
          <AppRouter />
        </AuthProvider>
      </MemoryRouter>,
    )

  const iniciarLogin = () => {
    fireEvent.change(screen.getByLabelText(/Correo electrónico/i), {
      target: { value: CREDENCIALES.correo },
    })
    fireEvent.change(screen.getByLabelText(/Contraseña/i), {
      target: { value: CREDENCIALES.password },
    })
    fireEvent.click(screen.getByRole('button', { name: /Iniciar Sesión/i }))
  }

  it.each([
    { titulo: 'credenciales inválidas (401)', reply: { status: 401, data: { mensaje: 'Credenciales inválidas' } } as Reply, texto: 'Credenciales inválidas' },
    { titulo: 'error interno (500)', reply: { status: 500, data: { mensaje: 'Error interno del servidor' } } as Reply, texto: 'Error interno del servidor' },
    { titulo: 'timeout de red', reply: 'TIMEOUT' as Reply, texto: /Tiempo de espera agotado/i },
  ])('muestra un error amigable en el login ante $titulo sin colapsar', async ({ reply, texto }) => {
    installBackend(() => reply)
    renderApp('/login')

    iniciarLogin()

    expect(await screen.findByRole('alert')).toHaveTextContent(texto)
    expect(screen.getByRole('button', { name: /Iniciar Sesión/i })).toBeEnabled()
  })

  it('una sesión revocada en el servidor (401) limpia la sesión, redirige a /login e informa al usuario', async () => {
    sessionStore.setSession({
      token: 'jwt-revocado',
      correo: CREDENCIALES.correo,
      rol: 'ROLE_CLIENTE',
      clienteId: 10,
    })
    installBackend(() => ({ status: 401, data: { mensaje: 'SESION_REVOCADA_O_EXPIRADA' } }))

    renderApp('/catalogo')

    expect(await screen.findByRole('heading', { name: /Acceso al Comercio Digital/i })).toBeInTheDocument()
    expect(await screen.findByRole('alert')).toHaveTextContent(/cerrada desde otro dispositivo/i)
    expect(sessionStore.getToken()).toBeNull()
  })

  it('el flujo completo Login -> 2FA -> Catálogo no imprime contraseñas, OTP ni tokens en consola', async () => {
    const espias = [
      vi.spyOn(console, 'log').mockImplementation(() => undefined),
      vi.spyOn(console, 'info').mockImplementation(() => undefined),
      vi.spyOn(console, 'warn').mockImplementation(() => undefined),
      vi.spyOn(console, 'error').mockImplementation(() => undefined),
      vi.spyOn(console, 'debug').mockImplementation(() => undefined),
    ]
    installBackend((config) => {
      if (config.url === '/auth/login') {
        return { status: 200, data: { preAuthToken: 'pre-secreto-xyz', expiresIn: 300000, mensaje: 'OTP enviado' } }
      }
      if (config.url === '/auth/2fa/validar') {
        return {
          status: 200,
          data: {
            token: 'jwt-super-secreto',
            tokenType: 'Bearer',
            expiresIn: 3600000,
            correo: CREDENCIALES.correo,
            rol: 'ROLE_CLIENTE',
            clienteId: 10,
            plataforma: 'WEB',
          },
        }
      }
      return {
        status: 200,
        data: {
          codigo: 0,
          productos: [
            { idProducto: 101, producto: 'Recarga Telcel', idServicio: 1, servicio: 'Telefonía', precio: '100.00' },
          ],
        },
      }
    })
    renderApp('/login')

    iniciarLogin()
    fireEvent.change(await screen.findByLabelText(/Código de verificación/i), { target: { value: '654321' } })
    fireEvent.click(screen.getByRole('button', { name: /Verificar Código/i }))

    expect(await screen.findByText('Recarga Telcel')).toBeInTheDocument()

    const salida = espias.flatMap((espia) => espia.mock.calls.flat().map(String)).join(' ')
    for (const secreto of [CREDENCIALES.password, '654321', 'jwt-super-secreto', 'pre-secreto-xyz']) {
      expect(salida).not.toContain(secreto)
    }
  })
})
