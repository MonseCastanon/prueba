import axios, { AxiosError, AxiosHeaders } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { attachAuthInterceptors, setUnauthorizedHandler } from '../../src/core/api/authInterceptor'
import { axiosClient, createAxiosClient } from '../../src/core/api/axiosClient'
import { classifyError } from '../../src/core/api/errorClassifier'
import { sessionStore } from '../../src/core/security/sessionStore'
import { formatCurrency, formatDateTime } from '../../src/shared/utils/formatters'

describe('sessionStore', () => {
  beforeEach(() => {
    window.sessionStorage.clear()
    sessionStore.clearSession()
    sessionStore.consumeExpiredReason()
  })

  it('guarda, recupera y limpia la sesión en memoria y sessionStorage', () => {
    expect(sessionStore.getSession()).toBeNull()
    expect(sessionStore.getToken()).toBeNull()

    sessionStore.setSession({
      token: 'jwt-123',
      correo: 'ana@empresa.com',
      rol: 'ROLE_CLIENTE',
      clienteId: 10,
    })

    expect(sessionStore.getToken()).toBe('jwt-123')
    expect(sessionStore.getSession()?.correo).toBe('ana@empresa.com')

    sessionStore.clearSession('Sesión revocada')
    expect(sessionStore.getSession()).toBeNull()
    expect(sessionStore.consumeExpiredReason()).toBe('Sesión revocada')
    expect(sessionStore.consumeExpiredReason()).toBeNull()
  })

  it('recupera la sesión desde sessionStorage y maneja JSON corrupto', () => {
    window.sessionStorage.setItem(
      'ecommerce_active_session',
      JSON.stringify({ token: 't-stored', correo: 'b@empresa.com', rol: 'R', clienteId: 1 }),
    )
    expect(sessionStore.getSession()?.token).toBe('t-stored')

    sessionStore.clearSession()
    window.sessionStorage.setItem('ecommerce_active_session', '{corrupto')
    expect(sessionStore.getSession()).toBeNull()

    window.sessionStorage.setItem('ecommerce_active_session', JSON.stringify({ invalido: 1 }))
    expect(sessionStore.getSession()).toBeNull()
  })
})

describe('classifyError', () => {
  const makeAxiosError = (status: number, data: unknown, code?: string): AxiosError => {
    const headers = new AxiosHeaders()
    const config = { url: '/test', headers }
    const response = status > 0
      ? {
          status,
          statusText: 'ERR',
          headers,
          config,
          data,
        }
      : undefined
    return new AxiosError('Request failed', code, config, {}, response)
  }

  it('clasifica errores no-Axios', () => {
    expect(classifyError(new Error('Fallo local')).kind).toBe('SERVER_ERROR')
    expect(classifyError('otro').message).toBe('Error inesperado')
  })

  it('clasifica timeouts y errores de red sin respuesta', () => {
    const err = makeAxiosError(0, null, 'ECONNABORTED')
    const classified = classifyError(err)
    expect(classified.kind).toBe('TIMEOUT_OR_NETWORK')
    expect(classified.code).toBe('ECONNABORTED')
  })

  it('clasifica 401 por sesión revocada y 401 común', () => {
    const revoked = classifyError(
      makeAxiosError(401, { mensaje: 'SESION_REVOCADA_O_EXPIRADA' }),
    )
    expect(revoked.kind).toBe('SESSION_REVOKED')

    const common = classifyError(
      makeAxiosError(401, { mensaje: 'Credenciales inválidas' }),
    )
    expect(common.kind).toBe('UNAUTHORIZED')
    expect(common.message).toBe('Credenciales inválidas')
  })

  it('clasifica 409 conflicto de sesión activa', () => {
    const conflict = classifyError(
      makeAxiosError(409, {
        plataforma: 'MOBILE',
        fecha: '2026-01-01T10:00:00Z',
        mensaje: 'Ya existe sesión en MOBILE',
      }),
    )
    expect(conflict.kind).toBe('SESSION_CONFLICT')
    expect(conflict.conflictData?.plataforma).toBe('MOBILE')
  })

  it('clasifica 400, 404, 422, 429 y 500', () => {
    expect(
      classifyError(makeAxiosError(400, { mensaje: 'OTP expirado', detalles: { codigo: 'CODIGO_EXPIRADO' } })).kind,
    ).toBe('BAD_REQUEST')
    expect(classifyError(makeAxiosError(404, { mensaje: 'No existe' })).kind).toBe('NOT_FOUND')
    expect(classifyError(makeAxiosError(422, { mensaje: 'Saldo insuficiente' })).kind).toBe(
      'UNPROCESSABLE',
    )
    expect(classifyError(makeAxiosError(429, { mensaje: 'Demasiados intentos' })).kind).toBe(
      'RATE_LIMIT',
    )
    expect(classifyError(makeAxiosError(500, {})).kind).toBe('SERVER_ERROR')
  })
})

describe('authInterceptor y axiosClient', () => {
  beforeEach(() => {
    window.sessionStorage.clear()
    sessionStore.clearSession()
    setUnauthorizedHandler(null)
  })

  it('inyecta el Bearer token y limpia sesión ante 401 SESION_REVOCADA_O_EXPIRADA', async () => {
    const client = createAxiosClient()
    expect(axiosClient).toBeDefined()

    sessionStore.setSession({
      token: 'tok-activo',
      correo: 'ana@empresa.com',
      rol: 'ROLE_CLIENTE',
      clienteId: 1,
    })

    const onUnauth = vi.fn()
    setUnauthorizedHandler(onUnauth)

    let capturedAuthHeader: string | undefined
    client.defaults.adapter = async (config) => {
      capturedAuthHeader = config.headers.get('Authorization') as string | undefined
      throw new AxiosError(
        'Unauthorized',
        'ERR_BAD_REQUEST',
        config,
        {},
        {
          status: 401,
          statusText: 'Unauthorized',
          headers: new AxiosHeaders(),
          config,
          data: { mensaje: 'SESION_REVOCADA_O_EXPIRADA' },
        },
      )
    }

    await expect(client.get('/recurso')).rejects.toThrow()
    expect(capturedAuthHeader).toBe('Bearer tok-activo')
    expect(sessionStore.getToken()).toBeNull()
    expect(onUnauth).toHaveBeenCalledTimes(1)
  })

  it('deja pasar respuestas exitosas sin alterarlas', async () => {
    const custom = axios.create()
    attachAuthInterceptors(custom)
    custom.defaults.adapter = async (config) => ({
      data: { ok: true },
      status: 200,
      statusText: 'OK',
      headers: new AxiosHeaders(),
      config,
    })

    const res = await custom.get('/ping')
    expect(res.data).toEqual({ ok: true })
  })
})

describe('formatters', () => {
  it('formatea moneda y fechas con seguridad', () => {
    expect(formatCurrency(150)).toContain('150.00')
    expect(formatCurrency('250.5')).toContain('250.50')
    expect(formatCurrency('no-num')).toBe('$0.00')
    expect(formatCurrency(null)).toContain('0.00')

    expect(formatDateTime(null)).toBe('—')
    expect(formatDateTime('fecha-invalida')).toBe('fecha-invalida')
    expect(formatDateTime('2026-01-01T10:00:00Z')).not.toBe('—')
  })
})
