import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError, AxiosHeaders } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { axiosClient } from '../../src/core/api/axiosClient'
import { AuthGuard } from '../../src/core/guards/AuthGuard'
import { sessionStore } from '../../src/core/security/sessionStore'
import { AuthProvider } from '../../src/features/auth/context/AuthContext'
import { LoginPage } from '../../src/features/auth/pages/LoginPage'
import { RegisterPage } from '../../src/features/auth/pages/RegisterPage'
import { authService } from '../../src/features/auth/services/authService'
import { onboardingCatalogService } from '../../src/features/auth/services/onboardingCatalogService'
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
            <Route path="/registro" element={<RegisterPage />} />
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
    vi.spyOn(onboardingCatalogService, 'getInfoPorCodigoPostal').mockResolvedValue([
      {
        id: 1,
        codigoPostal: '03940',
        municipioAlcaldia: 'Benito Juárez',
        colonia: 'Crédito Constructor',
        estadoNombre: 'Ciudad de México',
        activo: true,
      },
    ])
    vi.spyOn(onboardingCatalogService, 'getCallesCatalogo').mockResolvedValue([
      'Av. Insurgentes Sur',
      'Calle Minerva',
    ])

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
    vi.useFakeTimers({ shouldAdvanceTime: true })
    try {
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
        nombre: 'Ana María',
        apellidoPaterno: 'García',
      })
      vi.spyOn(authService, 'logout').mockResolvedValue()

      vi.spyOn(onboardingCatalogService, 'getInfoPorCodigoPostal').mockResolvedValue([
      {
        id: 1,
        codigoPostal: '03940',
        municipioAlcaldia: 'Benito Juárez',
        colonia: 'Crédito Constructor',
        estadoNombre: 'Ciudad de México',
        activo: true,
      },
    ])
    vi.spyOn(onboardingCatalogService, 'getCallesCatalogo').mockResolvedValue([
      'Av. Insurgentes Sur',
      'Calle Minerva',
    ])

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

      // El botón de reenviar inicia deshabilitado por 60 segundos
      const resendBtnInitial = screen.getByRole('button', {
        name: /Reenviar código \(60s\)/i,
      })
      expect(resendBtnInitial).toBeDisabled()

      // Probar validación de longitud de OTP
      fireEvent.change(screen.getByLabelText(/Código de verificación/i), {
        target: { value: '12' },
      })
      fireEvent.click(screen.getByRole('button', { name: /Verificar Código/i }))
      expect(await screen.findByText(/exactamente 6 dígitos/i)).toBeInTheDocument()

      // Avanzar 60 segundos para habilitar el botón de reenvío
      act(() => {
        vi.advanceTimersByTime(60_000)
      })
      const resendBtnEnabled = await screen.findByRole('button', {
        name: /^Reenviar código$/i,
      })
      expect(resendBtnEnabled).toBeEnabled()

      // Probar reenvío de código
      fireEvent.click(resendBtnEnabled)
      expect(
        await screen.findByText(/Se ha enviado un nuevo código/i),
      ).toBeInTheDocument()

      // Ingresar código válido de 6 dígitos
      fireEvent.change(screen.getByLabelText(/Código de verificación/i), {
        target: { value: '123456' },
      })
      fireEvent.click(screen.getByRole('button', { name: /Verificar Código/i }))

      expect(await screen.findByText('Vista Privada Catálogo')).toBeInTheDocument()
      expect(screen.getByText('Ana García')).toBeInTheDocument()

      // Cerrar sesión desde el Header (abre modal de confirmación)
      fireEvent.click(screen.getByRole('button', { name: /^Cerrar Sesión$/i }))
      expect(
        await screen.findByRole('heading', { name: /¿Cerrar sesión\?/i }),
      ).toBeInTheDocument()
      fireEvent.click(screen.getByRole('button', { name: /Sí, cerrar sesión/i }))
      await waitFor(() => {
        expect(
          screen.getByRole('heading', { name: /Acceso al Comercio Digital/i }),
        ).toBeInTheDocument()
      })
    } finally {
      vi.useRealTimers()
    }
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

    vi.spyOn(onboardingCatalogService, 'getInfoPorCodigoPostal').mockResolvedValue([
      {
        id: 1,
        codigoPostal: '03940',
        municipioAlcaldia: 'Benito Juárez',
        colonia: 'Crédito Constructor',
        estadoNombre: 'Ciudad de México',
        activo: true,
      },
    ])
    vi.spyOn(onboardingCatalogService, 'getCallesCatalogo').mockResolvedValue([
      'Av. Insurgentes Sur',
      'Calle Minerva',
    ])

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
    expect(screen.getByText(/MOBILE/i)).toBeInTheDocument()

    fireEvent.click(
      screen.getByRole('button', {
        name: /^Cerrar sesión$/i,
      }),
    )

    expect(
      await screen.findByRole('heading', { name: /Verificación en dos pasos/i }),
    ).toBeInTheDocument()
  })

  it('permite navegar a /registro, valida campos de onboarding y registra un cliente nuevo exitosamente', async () => {
    vi.spyOn(authService, 'sendRegistrationEmailCode').mockResolvedValueOnce()
    vi.spyOn(authService, 'verifyRegistrationEmailCode').mockResolvedValueOnce()
    vi.spyOn(authService, 'registerClient').mockResolvedValueOnce({
      timestamp: '2026-01-01T10:00:00Z',
      status: 201,
      mensaje: 'Cliente registrado exitosamente',
      datos: {
        id: 55,
        nombre: 'Juan',
        apellidoPaterno: 'Perez',
        apellidoMaterno: 'Lopez',
        correo: 'juan.perez@dominio.com',
        curp: 'PELJ950815HDFRPR01',
        rfc: 'PELJ950815XXX',
        cuentas: [
          {
            id: 1,
            numeroCuenta: '9080112233445566',
            saldo: 100.0,
            estatus: 'ACTIVA',
            activa: true,
          },
        ],
      },
    })

    vi.spyOn(onboardingCatalogService, 'getInfoPorCodigoPostal').mockResolvedValue([
      {
        id: 1,
        codigoPostal: '03940',
        municipioAlcaldia: 'Benito Juárez',
        colonia: 'Crédito Constructor',
        estadoNombre: 'Ciudad de México',
        activo: true,
      },
    ])
    vi.spyOn(onboardingCatalogService, 'getCallesCatalogo').mockResolvedValue([
      'Av. Insurgentes Sur',
      'Calle Minerva',
    ])

    renderWithRouter('/login')

    fireEvent.click(screen.getByRole('link', { name: /Regístrese aquí/i }))
    expect(
      await screen.findByRole('heading', { name: /Apertura de Cuenta Digital/i }),
    ).toBeInTheDocument()

    // Paso 1 (25%): Intentar continuar vacío -> valida nombre
    expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '25')
    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))
    expect(
      await screen.findByText(/El nombre es obligatorio y solo debe contener letras/i),
    ).toBeInTheDocument()

    // Llenar Paso 1: Datos Personales
    fireEvent.change(screen.getByLabelText(/^Nombre \*/i), { target: { value: 'Juan' } })
    fireEvent.change(screen.getByLabelText(/Apellido paterno \*/i), {
      target: { value: 'Perez' },
    })
    fireEvent.change(screen.getByLabelText(/Apellido materno \*/i), {
      target: { value: 'Lopez' },
    })
    fireEvent.change(screen.getByLabelText(/Fecha de nacimiento \*/i), {
      target: { value: '1995-08-15' },
    })
    fireEvent.change(screen.getByLabelText(/CURP \(18 caracteres\) \*/i), {
      target: { value: 'pelj950815hdfrpr01' },
    })
    fireEvent.change(screen.getByLabelText(/RFC \(13 caracteres\) \*/i), {
      target: { value: 'pelj950815xxx' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))

    // Paso 2 (50%): Contacto y Laboral
    await waitFor(() => {
      expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '50')
    })
    fireEvent.change(screen.getByLabelText(/Correo electrónico \*/i), {
      target: { value: 'juan.perez@dominio.com' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Enviar código/i }))
    expect(
      await screen.findByLabelText(/Código de verificación de correo \(6 dígitos\) \*/i),
    ).toBeInTheDocument()
    fireEvent.change(
      screen.getByLabelText(/Código de verificación de correo \(6 dígitos\) \*/i),
      { target: { value: '654321' } },
    )
    fireEvent.click(screen.getByRole('button', { name: /Verificar correo/i }))
    expect(
      await screen.findByText(/Correo verificado correctamente/i),
    ).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText(/Teléfono móvil \(10 dígitos\) \*/i), {
      target: { value: '5512345678' },
    })
    fireEvent.change(screen.getByLabelText(/Ocupación \*/i), {
      target: { value: 'Abogado / Asesor Jurídico' },
    })
    fireEvent.change(screen.getByLabelText(/Empresa \*/i), {
      target: { value: 'Tech Solutions SA' },
    })
    fireEvent.change(screen.getByLabelText(/Ingreso mensual \(MXN\) \*/i), {
      target: { value: '45000' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))

    // Paso 3 (75%): Domicilio (CP verifica y autocompleta estado, municipio y colonia; calle desde catálogo)
    await waitFor(() => {
      expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '75')
    })
    fireEvent.change(screen.getByLabelText(/Código postal \(5 dígitos\) \*/i), {
      target: { value: '03940' },
    })
    expect(
      await screen.findByText(/Código postal verificado: Benito Juárez, Ciudad de México/i),
    ).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText(/^Calle \*/i), {
      target: { value: 'Av. Insurgentes Sur' },
    })
    fireEvent.change(screen.getByLabelText(/Número exterior \*/i), {
      target: { value: '1602' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))

    // Paso 4 (100%): Seguridad y PIN
    await waitFor(() => {
      expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '100')
    })
    fireEvent.change(screen.getByLabelText(/^Contraseña \*/i), {
      target: { value: 'SeguroPass2026*' },
    })
    fireEvent.change(screen.getByLabelText(/Confirmar contraseña \*/i), {
      target: { value: 'SeguroPass2026*' },
    })
    fireEvent.change(screen.getByLabelText(/PIN transaccional \(4 a 6 dígitos\) \*/i), {
      target: { value: '4829' },
    })

    fireEvent.click(screen.getByRole('button', { name: /Crear Cuenta Digital/i }))

    expect(
      await screen.findByRole('heading', { name: /¡Registro completado exitosamente!/i }),
    ).toBeInTheDocument()
    expect(screen.getByText('9080112233445566')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /Ir a Iniciar Sesión/i }))
    expect(
      await screen.findByRole('heading', { name: /Acceso al Comercio Digital/i }),
    ).toBeInTheDocument()
  })
})
