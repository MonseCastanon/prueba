import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { axiosClient } from '../../src/core/api/axiosClient'
import { AppRouter } from '../../src/core/router/AppRouter'
import { sessionStore } from '../../src/core/security/sessionStore'
import { AuthProvider } from '../../src/features/auth/context/AuthContext'
import type { ClienteRegistradoResponse } from '../../src/features/auth/types/authTypes'
import { catalogService } from '../../src/features/catalog/services/catalogService'
import {
  buildSafeClientePatchPayload,
  profileService,
} from '../../src/features/profile/services/profileService'

const MOCK_PROFILE: ClienteRegistradoResponse = {
  id: 10,
  nombre: 'Ana',
  segundoNombre: 'María',
  apellidoPaterno: 'García',
  apellidoMaterno: 'Hernández',
  fechaNacimiento: '1992-05-14',
  curp: 'GAHA920514MDFRRNA9',
  rfc: 'GAHA920514AB1',
  sexo: 'F',
  nacionalidad: 'MEX',
  estadoCivil: 'SOLTERO',
  correo: 'ana@empresa.com',
  telefonoMovil: '5512345678',
  telefonoAlternativo: '5587654321',
  ocupacion: 'Arquitecta de Software',
  empresa: 'GestoPago Digital',
  ingresoMensual: 55000,
  activo: true,
  cuentas: [
    {
      id: 77,
      numeroCuenta: '9080512384',
      saldo: 12450.75,
      estatus: 'ACTIVA',
      activa: true,
    },
  ],
}

describe('profileService HTTP contracts & payload safety', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('consulta POST /clientes/consulta y envía PATCH /clientes sin incluir curp ni rfc', async () => {
    const postSpy = vi.spyOn(axiosClient, 'post').mockResolvedValueOnce({
      data: {
        timestamp: '2026-11-24T10:00:00Z',
        status: 200,
        mensaje: 'Consulta ejecutada exitosamente',
        datos: [MOCK_PROFILE],
      },
    })

    const fetched = await profileService.getAuthenticatedProfile()
    expect(postSpy).toHaveBeenCalledWith('/clientes/consulta', {})
    expect(fetched?.curp).toBe('GAHA920514MDFRRNA9')

    const patchSpy = vi.spyOn(axiosClient, 'patch').mockResolvedValueOnce({
      data: {
        timestamp: '2026-11-24T10:05:00Z',
        status: 200,
        mensaje: 'Cliente actualizado parcialmente con éxito',
        datos: {
          ...MOCK_PROFILE,
          correo: 'ana.nuevo@empresa.com',
          estadoCivil: 'CASADO',
          ingresoMensual: 62000,
        },
      },
    })

    const safePayload = buildSafeClientePatchPayload({
      id: 10,
      correo: '  ANA.NUEVO@EMPRESA.COM ',
      telefonoMovil: '5512345678',
      telefonoAlternativo: '',
      estadoCivil: 'CASADO',
      ocupacion: 'Directora de Ingeniería',
      empresa: 'GestoPago Digital',
      ingresoMensual: 62000,
    })

    expect(safePayload).not.toHaveProperty('curp')
    expect(safePayload).not.toHaveProperty('rfc')
    expect(safePayload).not.toHaveProperty('telefonoAlternativo')
    expect(safePayload.correo).toBe('ana.nuevo@empresa.com')

    const updated = await profileService.patchProfile({
      id: 10,
      correo: 'ana.nuevo@empresa.com',
      telefonoMovil: '5512345678',
      telefonoAlternativo: '5599887766',
      estadoCivil: 'CASADO',
      ocupacion: 'Directora de Ingeniería',
      empresa: 'GestoPago Digital',
      ingresoMensual: 62000,
    })

    expect(patchSpy).toHaveBeenCalledTimes(1)
    const [calledUrl, calledBody] = patchSpy.mock.calls[0]
    expect(calledUrl).toBe('/clientes')
    expect(calledBody).toEqual({
      id: 10,
      correo: 'ana.nuevo@empresa.com',
      telefonoMovil: '5512345678',
      telefonoAlternativo: '5599887766',
      estadoCivil: 'CASADO',
      ocupacion: 'Directora de Ingeniería',
      empresa: 'GestoPago Digital',
      ingresoMensual: 62000,
    })
    expect(calledBody).not.toHaveProperty('curp')
    expect(calledBody).not.toHaveProperty('rfc')
    expect(updated.correo).toBe('ana.nuevo@empresa.com')
  })
})

describe('Sección Mi Perfil (/perfil) - UI, Navegación y Actualización de Sesión', () => {
  beforeEach(() => {
    window.sessionStorage.clear()
    catalogService.clearCache()
    vi.restoreAllMocks()

    sessionStore.setSession({
      token: 'jwt-valid-profile',
      correo: 'ana@empresa.com',
      rol: 'ROLE_CLIENTE',
      clienteId: 10,
      nombre: 'Ana',
      apellidoPaterno: 'García',
    })
  })

  const renderApp = (initialEntry = '/perfil') =>
    render(
      <MemoryRouter initialEntries={[initialEntry]}>
        <AuthProvider>
          <AppRouter />
        </AuthProvider>
      </MemoryRouter>,
    )

  it('navega a /perfil haciendo clic en el nombre del usuario en el Header', async () => {
    vi.spyOn(catalogService, 'getCatalog').mockResolvedValue([])
    vi.spyOn(profileService, 'getAuthenticatedProfile').mockResolvedValue(MOCK_PROFILE)

    renderApp('/catalogo')

    // Navegar haciendo clic sobre el nombre del titular en el Header
    const userChipLink = screen.getByRole('link', { name: /Ana García/i })
    expect(userChipLink).not.toHaveClass('active')
    fireEvent.click(userChipLink)

    expect(
      await screen.findByRole('heading', { name: 'Identidad Oficial y Cuenta Bancaria' }),
    ).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Ana García/i })).toHaveClass('active')
    expect(screen.getByRole('link', { name: /Ana García/i })).toHaveAttribute(
      'aria-current',
      'page',
    )
  })

  it('muestra el bloque de solo lectura (Identidad Oficial y Cuenta Bancaria) con los datos de POST /clientes/consulta', async () => {
    vi.spyOn(profileService, 'getAuthenticatedProfile').mockResolvedValue(MOCK_PROFILE)

    renderApp('/perfil')

    expect(await screen.findByTestId('profile-fullname')).toHaveTextContent(
      'Ana María García Hernández',
    )
    expect(screen.getByTestId('profile-curp')).toHaveTextContent('GAHA920514MDFRRNA9')
    expect(screen.getByTestId('profile-rfc')).toHaveTextContent('GAHA920514AB1')
    expect(screen.getByTestId('profile-birthdate')).toHaveTextContent('1992-05-14')
    expect(screen.getByTestId('profile-sex')).toHaveTextContent('Femenino (F)')
    expect(screen.getByTestId('profile-nationality')).toHaveTextContent('MEX')
    expect(screen.getByTestId('profile-account-number')).toHaveTextContent('9080512384')
    expect(screen.getByTestId('profile-account-status')).toHaveTextContent('ACTIVA')
    expect(screen.getByTestId('profile-account-balance')).toHaveTextContent('12,450.75')
    expect(screen.getAllByText('Verificado').length).toBeGreaterThanOrEqual(3)
  })

  it('valida los campos editables y guarda cambios vía PATCH /clientes actualizando la sesión y mostrando confirmación visual', async () => {
    vi.spyOn(profileService, 'getAuthenticatedProfile').mockResolvedValue(MOCK_PROFILE)
    const patchSpy = vi.spyOn(profileService, 'patchProfile').mockResolvedValue({
      ...MOCK_PROFILE,
      correo: 'ana.actualizada@empresa.com',
      telefonoMovil: '5599998888',
      telefonoAlternativo: '5511112222',
      estadoCivil: 'CASADO',
      ocupacion: 'VP de Ingeniería',
      empresa: 'FinTech MX',
      ingresoMensual: 75000,
    })

    renderApp('/perfil')

    await screen.findByTestId('profile-fullname')

    // Probar validación de teléfono móvil incompleto
    const telInput = screen.getByLabelText(/Teléfono móvil \(10 dígitos\) \*/i)
    fireEvent.change(telInput, { target: { value: '55123' } })
    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))

    expect(
      await screen.findByText(
        /El teléfono móvil debe contener exactamente 10 dígitos numéricos/i,
      ),
    ).toBeInTheDocument()
    expect(patchSpy).not.toHaveBeenCalled()

    // Completar campos editables válidos
    fireEvent.change(screen.getByLabelText(/Correo electrónico \*/i), {
      target: { value: 'ana.actualizada@empresa.com' },
    })
    fireEvent.change(telInput, { target: { value: '5599998888' } })
    fireEvent.change(
      screen.getByLabelText(/Teléfono alternativo \(opcional, 10 dígitos\)/i),
      { target: { value: '5511112222' } },
    )
    fireEvent.change(screen.getByLabelText(/Estado civil \*/i), {
      target: { value: 'CASADO' },
    })
    fireEvent.change(screen.getByLabelText(/Ocupación \*/i), {
      target: { value: 'VP de Ingeniería' },
    })
    fireEvent.change(screen.getByLabelText(/Empresa \*/i), {
      target: { value: 'FinTech MX' },
    })
    fireEvent.change(screen.getByLabelText(/Ingreso mensual \(MXN\) \*/i), {
      target: { value: '75000' },
    })

    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))

    expect(
      await screen.findByText(
        /Sus datos de contacto e información laboral se actualizaron correctamente/i,
      ),
    ).toBeInTheDocument()

    expect(patchSpy).toHaveBeenCalledWith({
      id: 10,
      correo: 'ana.actualizada@empresa.com',
      telefonoMovil: '5599998888',
      telefonoAlternativo: '5511112222',
      estadoCivil: 'CASADO',
      ocupacion: 'VP de Ingeniería',
      empresa: 'FinTech MX',
      ingresoMensual: 75000,
    })

    // Verificar que el contexto de sesión y sessionStore actualizaron el correo
    await waitFor(() => {
      expect(sessionStore.getSession()?.correo).toBe('ana.actualizada@empresa.com')
    })
    expect(screen.getByRole('link', { name: /Ana García/i })).toHaveAttribute(
      'title',
      'Ir a Mi Perfil (ana.actualizada@empresa.com)',
    )

    // Probar botón de "Actualizar datos"
    fireEvent.click(screen.getByRole('button', { name: /Actualizar datos/i }))
    await waitFor(() => {
      expect(profileService.getAuthenticatedProfile).toHaveBeenCalledTimes(2)
    })
  })

  it('valida todos los campos del formulario editable y maneja errores de red en consulta y actualización', async () => {
    vi.spyOn(profileService, 'getAuthenticatedProfile').mockResolvedValueOnce({
      ...MOCK_PROFILE,
      sexo: 'M',
      cuentas: [],
    })
    vi.spyOn(profileService, 'patchProfile').mockRejectedValueOnce(
      new Error('El correo electrónico ya se encuentra registrado'),
    )

    renderApp('/perfil')

    expect(await screen.findByTestId('profile-sex')).toHaveTextContent('Masculino (M)')
    expect(screen.getByTestId('profile-account-number')).toHaveTextContent(
      'Sin cuenta asignada',
    )

    // 1. Correo inválido
    fireEvent.change(screen.getByLabelText(/Correo electrónico \*/i), {
      target: { value: 'correo-invalido' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))
    expect(
      await screen.findByText(/Ingrese un correo electrónico válido/i),
    ).toBeInTheDocument()

    // Restaurar correo válido y probar teléfono alternativo inválido
    fireEvent.change(screen.getByLabelText(/Correo electrónico \*/i), {
      target: { value: 'ana@empresa.com' },
    })
    fireEvent.change(
      screen.getByLabelText(/Teléfono alternativo \(opcional, 10 dígitos\)/i),
      { target: { value: '5512' } },
    )
    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))
    expect(
      await screen.findByText(
        /El teléfono alternativo debe contener exactamente 10 dígitos numéricos/i,
      ),
    ).toBeInTheDocument()

    // Limpiar teléfono alternativo y probar ocupación inválida
    fireEvent.change(
      screen.getByLabelText(/Teléfono alternativo \(opcional, 10 dígitos\)/i),
      { target: { value: '' } },
    )
    fireEvent.change(screen.getByLabelText(/Ocupación \*/i), {
      target: { value: '' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))
    expect(
      await screen.findByText(
        /La ocupación es obligatoria y sin caracteres especiales/i,
      ),
    ).toBeInTheDocument()

    // Restaurar ocupación y probar empresa inválida
    fireEvent.change(screen.getByLabelText(/Ocupación \*/i), {
      target: { value: 'Arquitecta' },
    })
    fireEvent.change(screen.getByLabelText(/Empresa \*/i), {
      target: { value: '' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))
    expect(
      await screen.findByText(
        /La empresa es obligatoria y sin caracteres especiales/i,
      ),
    ).toBeInTheDocument()

    // Restaurar empresa y probar ingreso mensual <= 0
    fireEvent.change(screen.getByLabelText(/Empresa \*/i), {
      target: { value: 'GestoPago' },
    })
    fireEvent.change(screen.getByLabelText(/Ingreso mensual \(MXN\) \*/i), {
      target: { value: '0' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))
    expect(
      await screen.findByText(/El ingreso mensual debe ser mayor a cero/i),
    ).toBeInTheDocument()

    // Ingreso válido -> dispara patchProfile que falla con error del servidor
    fireEvent.change(screen.getByLabelText(/Ingreso mensual \(MXN\) \*/i), {
      target: { value: '45000' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Guardar Cambios/i }))
    expect(
      await screen.findByText(/El correo electrónico ya se encuentra registrado/i),
    ).toBeInTheDocument()
  })
})
