import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError, AxiosHeaders } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { axiosClient } from '../../src/core/api/axiosClient'
import { AuthGuard } from '../../src/core/guards/AuthGuard'
import { sessionStore } from '../../src/core/security/sessionStore'
import { AuthProvider } from '../../src/features/auth/context/AuthContext'
import { LoginPage } from '../../src/features/auth/pages/LoginPage'
import { authService } from '../../src/features/auth/services/authService'
import { MainLayout } from '../../src/shared/layouts/MainLayout'

describe('authService HTTP calls', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('invoca los endpoints de autenticación con los payloads esperados', async () => {
    const postSpy = vi.spyOn(axiosClient, 'post')

    postSpy.mockResolvedValueOnce({
      data: { preAuthToken: 'pre-1', expiresIn: 300000, mensaje: 'OTP enviado' },
    })
    const loginRes = await authService.login({
      correo: 'ana@empresa.com',
      password: 'Secret',
      plataforma: 'WEB',
    })
    expect(loginRes.preAuthToken).toBe('pre-1')

    postSpy.mockResolvedValueOnce({
      data: { preAuthToken: 'pre-2', expiresIn: 300000, mensaje: 'OTP enviado' },
    })
    const forceRes = await authService.forceCloseAndLogin({
      correo: 'ana@empresa.com',
      password: 'Secret',
      plataforma: 'WEB',
    })
    expect(forceRes.preAuthToken).toBe('pre-2')

    postSpy.mockResolvedValueOnce({
      data: {
        token: 'jwt-final',
        tokenType: 'Bearer',
        expiresIn: 86400000,
        correo: 'ana@empresa.com',
        rol: 'ROLE_CLIENTE',
        clienteId: 10,
        plataforma: 'WEB',
      },
    })
    const verifyRes = await authService.verifyOtp({ preAuthToken: 'pre-2', codigo: '123456' })
    expect(verifyRes.token).toBe('jwt-final')

    postSpy.mockResolvedValueOnce({ data: {} })
    await authService.resendOtp({ preAuthToken: 'pre-2' })

    postSpy.mockResolvedValueOnce({ data: {} })
    await authService.logout()

    expect(postSpy).toHaveBeenCalledTimes(5)
  })
})

describe('AuthGuard, LoginPage, 2FA y Conflicto de Sesión 409', () => {
  beforeEach(() => {
    window.sessionStorage.clear()
    sessionStore.clearSession()
    sessionStore.consumeExpiredReason()
    vi.restoreAllMocks()
  })

  const renderWithRouter = (initialEntry = '/catalogo') =>
    render(
      <MemoryRouter initialEntries={[initialEntry]}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route
              path="/catalogo"
              element={
                <AuthGuard>
                  <MainLayout>
                    <div>Vista Privada Catálogo</div>
                  </MainLayout>
                </AuthGuard>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    )

  it('bloquea el acceso a rutas protegidas sin sesión y redirige a /login', () => {
    renderWithRouter('/catalogo')
    expect(screen.getByRole('heading', { name: /Acceso al Comercio Digital/i })).toBeInTheDocument()
  })

  it('valida campos del formulario de login antes de llamar al servidor', async () => {
    renderWithRouter('/login')

    fireEvent.click(screen.getByRole('button', { name: /Iniciar Sesión/i }))
    expect(await screen.findByText(/Ingrese un correo electrónico válido/i)).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText(/Correo electrónico/i), {
      target: { value: 'ana@empresa.com' },
    })
    fireEvent.change(screen.getByLabelText(/Contraseña/i), {
      target: { value: '12' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Iniciar Sesión/i }))
    expect(await screen.findByText(/La contraseña es obligatoria/i)).toBeInTheDocument()
  })

  it('completa el flujo Login -> OTP 2FA (con reenvío) -> acceso a ruta privada y logout', async () => {
    vi.spyOn(authService, 'login').mockResolvedValue({
      preAuthToken: 'pre-tok',
      expiresIn: 300000,
      mensaje: 'Código enviado',
    })
    vi.spyOn(authService, 'resendOtp').mockResolvedValue()
    vi.spyOn(authService, 'verifyOtp').mockResolvedValue({
      token: 'jwt-ok',
      tokenType: 'Bearer',
      expiresIn: 86400000,
      correo: 'ana@empresa.com',
      rol: 'ROLE_CLIENTE',
      clienteId: 10,
      plataforma: 'WEB',
    })
    vi.spyOn(authService, 'logout').mockResolvedValue()

    renderWithRouter('/login')

    fireEvent.change(screen.getByLabelText(/Correo electrónico/i), {
      target: { value: 'ana@empresa.com' },
    })
    fireEvent.change(screen.getByLabelText(/Contraseña/i), {
      target: { value: 'Password123' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Iniciar Sesión/i }))

    expect(
      await screen.findByRole('heading', { name: /Verificación en dos pasos/i }),
    ).toBeInTheDocument()

    // Probar validación de longitud de OTP
    fireEvent.change(screen.getByLabelText(/Código de verificación/i), {
      target: { value: '12' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Verificar Código/i }))
    expect(await screen.findByText(/exactamente 6 dígitos/i)).toBeInTheDocument()

    // Probar reenvío de código
    fireEvent.click(screen.getByRole('button', { name: /Reenviar código/i }))
    expect(
      await screen.findByText(/Se ha enviado un nuevo código/i),
    ).toBeInTheDocument()

    // Ingresar código válido de 6 dígitos
    fireEvent.change(screen.getByLabelText(/Código de verificación/i), {
      target: { value: '123456' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Verificar Código/i }))

    expect(await screen.findByText('Vista Privada Catálogo')).toBeInTheDocument()
    expect(screen.getByText('ana@empresa.com')).toBeInTheDocument()

    // Cerrar sesión desde el Header
    fireEvent.click(screen.getByRole('button', { name: /Cerrar Sesión/i }))
    await waitFor(() => {
      expect(
        screen.getByRole('heading', { name: /Acceso al Comercio Digital/i }),
      ).toBeInTheDocument()
    })
  })

  it('muestra SessionConflictModal ante HTTP 409 y permite forzar el cierre de la otra sesión', async () => {
    const headers = new AxiosHeaders()
    const config = { url: '/auth/login', headers }
    const conflictError = new AxiosError('Conflict', 'ERR_BAD_REQUEST', config, {}, {
      status: 409,
      statusText: 'Conflict',
      headers,
      config,
      data: {
        plataforma: 'MOBILE',
        fecha: '2026-01-01T10:00:00Z',
        mensaje: 'Ya existe una sesión activa en la plataforma MOBILE',
      },
    })

    vi.spyOn(authService, 'login').mockRejectedValueOnce(conflictError)
    vi.spyOn(authService, 'forceCloseAndLogin').mockResolvedValueOnce({
      preAuthToken: 'pre-after-force',
      expiresIn: 300000,
      mensaje: 'OTP enviado',
    })

    renderWithRouter('/login')

    fireEvent.change(screen.getByLabelText(/Correo electrónico/i), {
      target: { value: 'ana@empresa.com' },
    })
    fireEvent.change(screen.getByLabelText(/Contraseña/i), {
      target: { value: 'Password123' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Iniciar Sesión/i }))

    expect(
      await screen.findByRole('heading', { name: /Sesión activa detectada/i }),
    ).toBeInTheDocument()
    expect(screen.getByText(/Aplicación Móvil/i)).toBeInTheDocument()

    fireEvent.click(
      screen.getByRole('button', {
        name: /Cerrar sesión en el otro dispositivo y continuar aquí/i,
      }),
    )

    expect(
      await screen.findByRole('heading', { name: /Verificación en dos pasos/i }),
    ).toBeInTheDocument()
  })
})
