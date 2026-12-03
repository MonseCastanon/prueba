import { act, fireEvent, render, renderHook, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { axiosClient } from '../../src/core/api/axiosClient'
import { RegisterForm } from '../../src/features/auth/components/RegisterForm'
import { authService } from '../../src/features/auth/services/authService'
import {
  CATALOGO_VIALIDADES_SUGERIDAS,
  FALLBACK_ESTADOS_MEXICO,
  onboardingCatalogService,
} from '../../src/features/auth/services/onboardingCatalogService'
import { usePurchase } from '../../src/features/purchase/hooks/usePurchase'
import { purchaseService } from '../../src/features/purchase/services/purchaseService'

describe('onboardingCatalogService (CP, municipios y catálogo de calles)', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('obtiene estados, municipios, código postal y calles con respaldo local ante fallo', async () => {
    const getSpy = vi.spyOn(axiosClient, 'get')
    const postSpy = vi.spyOn(axiosClient, 'post')

    getSpy.mockResolvedValueOnce({
      data: { datos: [{ cve_ent: '09', clave: 'CDMX', nombre: 'Ciudad de México' }] },
    })
    expect(await onboardingCatalogService.getEstadosMexico()).toEqual(['Ciudad de México'])

    getSpy.mockResolvedValueOnce({ data: { datos: [] } })
    expect(await onboardingCatalogService.getEstadosMexico()).toEqual(FALLBACK_ESTADOS_MEXICO)

    getSpy.mockRejectedValueOnce(new Error('offline'))
    expect(await onboardingCatalogService.getEstadosMexico()).toEqual(FALLBACK_ESTADOS_MEXICO)

    expect(await onboardingCatalogService.getMunicipiosPorEstado('   ')).toEqual([])

    postSpy.mockResolvedValueOnce({
      data: { datos: { estado: 'Jalisco', totalMunicipios: 1, municipios: ['Guadalajara'] } },
    })
    expect(await onboardingCatalogService.getMunicipiosPorEstado('Jalisco')).toEqual(['Guadalajara'])

    postSpy.mockRejectedValueOnce(new Error('offline'))
    const fallbackJal = await onboardingCatalogService.getMunicipiosPorEstado('Jalisco')
    expect(fallbackJal).toContain('Zapopan')

    postSpy.mockRejectedValueOnce(new Error('offline'))
    expect(await onboardingCatalogService.getMunicipiosPorEstado('Inexistente')).toEqual([])

    expect(await onboardingCatalogService.getInfoPorCodigoPostal('123')).toEqual([])
    postSpy.mockResolvedValueOnce({
      data: {
        datos: [
          {
            id: 1,
            codigoPostal: '03940',
            municipioAlcaldia: 'Benito Juárez',
            colonia: 'Crédito Constructor',
            estadoNombre: 'Ciudad de México',
            activo: true,
          },
        ],
      },
    })
    const cpData = await onboardingCatalogService.getInfoPorCodigoPostal('03940')
    expect(cpData).toHaveLength(1)
    expect(cpData[0].colonia).toBe('Crédito Constructor')

    postSpy.mockRejectedValueOnce(new Error('404'))
    expect(await onboardingCatalogService.getInfoPorCodigoPostal('99999')).toEqual([])

    postSpy.mockResolvedValueOnce({
      data: { datos: ['Av. Insurgentes Sur', 'Calle Minerva'] },
    })
    expect(
      await onboardingCatalogService.getCallesCatalogo({ codigoPostal: '03940' }),
    ).toEqual(['Av. Insurgentes Sur', 'Calle Minerva'])

    postSpy.mockRejectedValueOnce(new Error('offline'))
    expect(await onboardingCatalogService.getCallesCatalogo()).toEqual(
      CATALOGO_VIALIDADES_SUGERIDAS,
    )

    const ocupaciones = await onboardingCatalogService.getOcupacionesCatalogo()
    expect(ocupaciones).toContain('Abogado / Asesor Jurídico')
  })
})

describe('RegisterForm validación de CP inválido y profesiones con "/"', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('bloquea el avance si el código postal no existe y acepta profesiones con "/"', async () => {
    vi.spyOn(onboardingCatalogService, 'getEstadosMexico').mockResolvedValue([
      'Ciudad de México',
      'Jalisco',
    ])
    vi.spyOn(onboardingCatalogService, 'getCallesCatalogo').mockResolvedValue([
      'Av. Insurgentes Sur',
      'Calle Minerva',
    ])
    vi.spyOn(onboardingCatalogService, 'getMunicipiosPorEstado').mockResolvedValue([
      'Benito Juárez',
    ])
    vi.spyOn(onboardingCatalogService, 'getInfoPorCodigoPostal')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([
        {
          id: 1,
          codigoPostal: '06000',
          municipioAlcaldia: 'Cuauhtémoc',
          colonia: 'Centro',
          estadoNombre: 'Ciudad de México',
          activo: true,
        },
        {
          id: 2,
          codigoPostal: '06000',
          municipioAlcaldia: 'Cuauhtémoc',
          colonia: 'Centro Histórico',
          estadoNombre: 'Ciudad de México',
          activo: true,
        },
      ])
    vi.spyOn(authService, 'sendRegistrationEmailCode').mockResolvedValue(undefined)
    vi.spyOn(authService, 'verifyRegistrationEmailCode').mockResolvedValue(undefined)

    const onSubmit = vi.fn().mockResolvedValue(true)

    render(
      <MemoryRouter>
        <RegisterForm loading={false} onSubmit={onSubmit} />
      </MemoryRouter>,
    )

    // Paso 1
    fireEvent.change(screen.getByLabelText(/^Nombre \*/i), { target: { value: 'Ana' } })
    fireEvent.change(screen.getByLabelText(/Apellido paterno \*/i), { target: { value: 'Lopez' } })
    fireEvent.change(screen.getByLabelText(/Apellido materno \*/i), { target: { value: 'Cruz' } })
    fireEvent.change(screen.getByLabelText(/Fecha de nacimiento \*/i), {
      target: { value: '1992-05-10' },
    })
    fireEvent.change(screen.getByLabelText(/CURP \(18 caracteres\) \*/i), {
      target: { value: 'LOCA920510MDFRPR01' },
    })
    fireEvent.change(screen.getByLabelText(/RFC \(13 caracteres\) \*/i), {
      target: { value: 'LOCA920510XXX' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))

    // Paso 2 con profesión que incluye "/"
    await waitFor(() => {
      expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '50')
    })
    fireEvent.change(screen.getByLabelText(/Correo electrónico \*/i), {
      target: { value: 'ana@dominio.com' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Enviar código/i }))
    fireEvent.change(
      await screen.findByLabelText(/Código de verificación de correo \(6 dígitos\) \*/i),
      { target: { value: '123456' } },
    )
    fireEvent.click(screen.getByRole('button', { name: /Verificar correo/i }))
    await screen.findByText(/Correo verificado correctamente/i)

    fireEvent.change(screen.getByLabelText(/Teléfono móvil \(10 dígitos\) \*/i), {
      target: { value: '5511223344' },
    })
    fireEvent.change(screen.getByLabelText(/Ocupación \*/i), {
      target: { value: 'Médico Cirujano / Especialista' },
    })
    fireEvent.change(screen.getByLabelText(/Empresa \*/i), {
      target: { value: 'Clínica Salud / Norte' },
    })
    fireEvent.change(screen.getByLabelText(/Ingreso mensual \(MXN\) \*/i), {
      target: { value: '50000' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))

    // Paso 3: CP inválido muestra error y bloquea avance
    await waitFor(() => {
      expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '75')
    })
    fireEvent.change(screen.getByLabelText(/Código postal \(5 dígitos\) \*/i), {
      target: { value: '99999' },
    })
    expect(
      await screen.findByText(/El código postal ingresado no existe o no pudo verificarse/i),
    ).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))
    expect(
      await screen.findByText(/El código postal debe verificarse correctamente/i),
    ).toBeInTheDocument()

    // Ahora ingresar CP válido: autorrellena y mantiene deshabilitados estado, municipio y colonia
    fireEvent.change(screen.getByLabelText(/Código postal \(5 dígitos\) \*/i), {
      target: { value: '06000' },
    })
    expect(
      await screen.findByText(/Código postal verificado: Cuauhtémoc, Ciudad de México/i),
    ).toBeInTheDocument()

    expect(screen.getByLabelText(/^Estado \*/i)).toHaveValue('Ciudad de México')
    expect(screen.getByLabelText(/^Estado \*/i)).toBeDisabled()
    expect(screen.getByLabelText(/Municipio o Alcaldía \*/i)).toHaveValue('Cuauhtémoc')
    expect(screen.getByLabelText(/Municipio o Alcaldía \*/i)).toBeDisabled()
    expect(screen.getByLabelText(/Colonia \*/i)).toHaveValue('Centro')
    expect(screen.getByLabelText(/Colonia \*/i)).toBeDisabled()

    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))
    expect(
      await screen.findByText(/Debe seleccionar una calle del catálogo/i),
    ).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText(/^Calle \*/i), {
      target: { value: 'Av. Insurgentes Sur' },
    })
    fireEvent.change(screen.getByLabelText(/Número exterior \*/i), {
      target: { value: '0' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Continuar/i }))
    expect(
      await screen.findByText(/El número exterior es obligatorio y debe ser numérico/i),
    ).toBeInTheDocument()
  })
})

describe('usePurchase idempotencia de IDDocumento', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('reutiliza el mismo IDDocumento DOC-YYYYMMDD-XXXXXXXX al reintentar la misma operación y genera uno nuevo tras reset', async () => {
    const executeSpy = vi
      .spyOn(purchaseService, 'executePurchase')
      .mockRejectedValueOnce(new Error('Fallo temporal'))
      .mockResolvedValueOnce({
        idTransaccion: 'tx-ok',
        idDocumento: 'DOC-20261201-AAAABBBB',
        upc: 'U0001',
        numeroCuenta: '****9012',
        idProducto: 101,
        idServicio: 1,
        referencia: '******5678',
        monto: 100,
        estado: 'EXITOSA',
        mensaje: 'Operación realizada con éxito',
        numAutorizacion: 'AUTH-1',
        idTx: 'T-1',
        fecha: '2026-12-01T12:00:00Z',
      })
    const verifySpy = vi.spyOn(purchaseService, 'verifyTransactionStatus').mockResolvedValueOnce({
      idTransaccion: 'tx-ok',
      idDocumento: 'DOC-20261201-AAAABBBB',
      upc: 'U0001',
      numeroCuenta: '****9012',
      idProducto: 101,
      idServicio: 1,
      referencia: '******5678',
      monto: 100,
      estado: 'EXITOSA',
      mensaje: 'Operación realizada con éxito',
      numAutorizacion: 'AUTH-1',
      idTx: 'T-1',
      fecha: '2026-12-01T12:00:00Z',
    })

    const { result } = renderHook(() => usePurchase())
    const input = {
      numeroCuenta: '9080123456789012',
      idServicio: 1,
      idProducto: 101,
      referencia: '5512345678',
      monto: 100,
      pin: '1234',
    }

    await act(async () => {
      await result.current.executePurchase(input)
    })
    const firstIdDoc = executeSpy.mock.calls[0][0].idDocumento
    expect(firstIdDoc).toMatch(/^DOC-\d{8}-[0-9A-F]{8}$/)

    await act(async () => {
      await result.current.executePurchase(input)
    })
    const secondIdDoc = executeSpy.mock.calls[1][0].idDocumento
    expect(secondIdDoc).toBe(firstIdDoc)

    await act(async () => {
      await result.current.verifyStatus(firstIdDoc, input.numeroCuenta)
    })
    expect(verifySpy).toHaveBeenCalledTimes(1)

    act(() => {
      result.current.resetPurchase()
    })
    expect(result.current.currentIdDocumento).toBeNull()
  })
})
