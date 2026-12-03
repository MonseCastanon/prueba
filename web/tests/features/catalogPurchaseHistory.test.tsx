import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError } from 'axios'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { axiosClient } from '../../src/core/api/axiosClient'
import { AppRouter } from '../../src/core/router/AppRouter'
import { sessionStore } from '../../src/core/security/sessionStore'
import { AuthProvider } from '../../src/features/auth/context/AuthContext'
import {
  catalogService,
  type CatalogProduct,
} from '../../src/features/catalog/services/catalogService'
import { historyService } from '../../src/features/history/services/historyService'
import { profileService } from '../../src/features/profile/services/profileService'
import {
  purchaseService,
  type PagoServicioResponse,
} from '../../src/features/purchase/services/purchaseService'

const SAMPLE_PRODUCTS: CatalogProduct[] = [
  {
    idProducto: 101,
    producto: 'Recarga Telcel $100',
    idServicio: 1,
    servicio: 'Telefonía',
    precio: '100.00',
    tipoReferencia: 'Número celular 10 dígitos',
    legend: 'Aplica a nivel nacional',
    activo: true,
  },
  {
    idProducto: 202,
    producto: 'Pago CFE Luz',
    idServicio: 2,
    servicio: 'Electricidad',
    precio: '0',
    tipoReferencia: 'Número de servicio CFE',
    activo: true,
  },
]

describe('Servicios HTTP de Catálogo, Compra e Historial', () => {
  beforeEach(() => {
    catalogService.clearCache()
    vi.restoreAllMocks()
  })

  it('catalogService obtiene del backend y reutiliza caché en memoria hasta forzar refresh', async () => {
    const getSpy = vi.spyOn(axiosClient, 'get').mockResolvedValue({
      data: {
        codigo: 0,
        mensaje: 'OK',
        claveEstado: 'OK',
        totalRegistros: 2,
        productos: SAMPLE_PRODUCTS,
      },
    })

    const first = await catalogService.getCatalog(false)
    const second = await catalogService.getCatalog(false)
    expect(first).toHaveLength(2)
    expect(second).toHaveLength(2)
    expect(getSpy).toHaveBeenCalledTimes(1)

    await catalogService.getCatalog(true)
    expect(getSpy).toHaveBeenCalledTimes(2)
  })

  it('purchaseService e historyService invocan axiosClient con los contratos esperados', async () => {
    const postSpy = vi.spyOn(axiosClient, 'post').mockResolvedValue({
      data: {
        status: 200,
        mensaje: 'OK',
        datos: {
          idTransaccion: 'tx-100',
          idDocumento: 'DOC-100',
          upc: 'U1',
          numeroCuenta: '****2384',
          idProducto: 101,
          idServicio: 1,
          referencia: '****5678',
          monto: 100,
          estado: 'EXITOSA',
          mensaje: 'Exitoso',
          fecha: '2026-01-01T00:00:00Z',
        },
      },
    })

    const resPay = await purchaseService.executePurchase({
      numeroCuenta: '9080512384',
      idServicio: 1,
      idProducto: 101,
      idDocumento: 'DOC-100',
      referencia: '5512345678',
      monto: 100,
      pin: '1234',
    })
    expect(resPay.idTransaccion).toBe('tx-100')

    const resVerify = await purchaseService.verifyTransactionStatus({
      idDocumento: 'DOC-100',
      numeroCuenta: '9080512384',
    })
    expect(resVerify.estado).toBe('EXITOSA')
    expect(postSpy).toHaveBeenCalledTimes(2)

    const getSpy = vi.spyOn(axiosClient, 'get').mockResolvedValue({
      data: {
        status: 200,
        mensaje: 'OK',
        datos: {
          contenido: [],
          pagina: 0,
          tamano: 10,
          totalElementos: 0,
          totalPaginas: 0,
        },
      },
    })

    const hist = await historyService.getSuccessfulPurchases(0, 10)
    expect(hist.totalElementos).toBe(0)
    expect(getSpy).toHaveBeenCalledTimes(1)

    postSpy.mockResolvedValueOnce({
      data: {
        status: 200,
        mensaje: 'OK',
        datos: [
          {
            id: 1,
            numeroCuenta: '9080112233445566',
            saldo: 1500,
            estatus: 'ACTIVA',
            activa: true,
          },
        ],
      },
    })
    const accounts = await profileService.getAuthenticatedAccounts()
    expect(accounts).toHaveLength(1)
    expect(accounts[0].numeroCuenta).toBe('9080112233445566')

    postSpy.mockResolvedValueOnce({ data: { status: 200, mensaje: 'OK' } })
    const emptyAccounts = await profileService.getAuthenticatedAccounts()
    expect(emptyAccounts).toEqual([])
  })
})

describe('Catálogo, Checkout Idempotente Anti-Doble-Clic e Historial', () => {
  beforeEach(() => {
    window.sessionStorage.clear()
    catalogService.clearCache()
    vi.restoreAllMocks()

    sessionStore.setSession({
      token: 'jwt-valid',
      correo: 'ana@empresa.com',
      rol: 'ROLE_CLIENTE',
      clienteId: 10,
    })
  })

  const renderAuthenticatedApp = (initialEntry: string) =>
    render(
      <MemoryRouter initialEntries={[initialEntry]}>
        <AuthProvider>
          <AppRouter />
        </AuthProvider>
      </MemoryRouter>,
    )

  it('carga el catálogo, filtra por categoría/búsqueda y navega al detalle del producto', async () => {
    const getCatalogSpy = vi
      .spyOn(catalogService, 'getCatalog')
      .mockResolvedValue(SAMPLE_PRODUCTS)

    renderAuthenticatedApp('/catalogo')

    expect(await screen.findByText('Recarga Telcel $100')).toBeInTheDocument()
    expect(screen.getByText('Aplica a nivel nacional')).toBeInTheDocument()
    expect(screen.getByText('Pago CFE Luz')).toBeInTheDocument()
    expect(getCatalogSpy).toHaveBeenCalledTimes(1)

    // Filtrar por categoría Electricidad seleccionándola en la lista
    fireEvent.click(screen.getByRole('checkbox', { name: 'Electricidad' }))
    expect(screen.queryByText('Recarga Telcel $100')).not.toBeInTheDocument()
    expect(screen.getByText('Pago CFE Luz')).toBeInTheDocument()

    // Seleccionar también Telefonía (selección múltiple en la lista)
    fireEvent.click(screen.getByRole('checkbox', { name: 'Telefonía' }))
    expect(screen.getByText('Recarga Telcel $100')).toBeInTheDocument()
    expect(screen.getByText('Pago CFE Luz')).toBeInTheDocument()

    // Volver a TODAS y filtrar por texto
    fireEvent.click(screen.getByRole('button', { name: 'TODAS' }))
    fireEvent.change(screen.getByPlaceholderText(/Buscar por nombre o servicio/i), {
      target: { value: 'Telcel' },
    })
    expect(screen.getByText('Recarga Telcel $100')).toBeInTheDocument()
    expect(screen.queryByText('Pago CFE Luz')).not.toBeInTheDocument()

    // Ir al detalle del producto
    fireEvent.click(screen.getByRole('link', { name: /Ver detalle/i }))
    expect(await screen.findByText(/Aplica a nivel nacional/i)).toBeInTheDocument()
    expect(screen.getByAltText(/Imagen detallada de Recarga Telcel/i)).toBeInTheDocument()
  })

  it('bloquea el doble clic en Checkout enviando una única petición con idDocumento UUID', async () => {
    vi.spyOn(catalogService, 'getCatalog').mockResolvedValue(SAMPLE_PRODUCTS)

    let resolvePurchase!: (value: PagoServicioResponse) => void
    const executeSpy = vi.spyOn(purchaseService, 'executePurchase').mockImplementation(
      () =>
        new Promise<PagoServicioResponse>((resolve) => {
          resolvePurchase = resolve
        }),
    )

    renderAuthenticatedApp('/checkout/101')

    expect(await screen.findByRole('heading', { name: /Confirmar Compra/i })).toBeInTheDocument()
    expect(screen.getByText(/Aplica a nivel nacional/i)).toBeInTheDocument()

    // Verificar cuenta bancaria y número de teléfono antes de abrir modal de PIN
    expect(screen.getByLabelText(/Número de cuenta bancaria/i)).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText(/Número de teléfono/i), {
      target: { value: '5512345678' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Comprar' }))

    expect(
      await screen.findByRole('heading', { name: /Autorización con PIN Transaccional/i }),
    ).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText('PIN Transaccional'), {
      target: { value: '1234' },
    })

    const confirmBtn = screen.getByRole('button', { name: /Confirmar y Pagar/i })

    // Simular doble clic rápido intencional
    fireEvent.click(confirmBtn)
    fireEvent.click(confirmBtn)

    expect(executeSpy).toHaveBeenCalledTimes(1)
    const sentPayload = executeSpy.mock.calls[0][0]
    expect(sentPayload.idDocumento.length).toBeGreaterThanOrEqual(8)
    expect(sentPayload.referencia).toBe('5512345678')
    expect(sentPayload.pin).toBe('1234')

    resolvePurchase({
      idTransaccion: 'tx-1',
      idDocumento: sentPayload.idDocumento,
      upc: 'U001',
      numeroCuenta: '****2384',
      idProducto: 101,
      idServicio: 1,
      referencia: '******5678',
      monto: 100,
      estado: 'EXITOSA',
      mensaje: 'Operación realizada con éxito',
      numAutorizacion: 'AUTH-999',
      idTx: 'T-1',
      fecha: '2026-01-01T12:00:00Z',
      legend: 'Aplica a nivel nacional',
    })

    expect(
      await screen.findByRole('heading', { name: /Resultado de la Transacción/i }),
    ).toBeInTheDocument()
    expect(
      screen.getByRole('heading', { name: /Comprobante enviado al correo/i }),
    ).toBeInTheDocument()
    expect(screen.getAllByText(/Aplica a nivel nacional/i).length).toBeGreaterThanOrEqual(2)
    fireEvent.click(screen.getByRole('button', { name: /Aceptar/i }))
    expect(screen.getByTestId('result-status-badge')).toHaveTextContent('EXITOSA')
    expect(screen.getByText('AUTH-999')).toBeInTheDocument()
    expect(screen.getByText(/Aplica a nivel nacional/i)).toBeInTheDocument()
  })

  it('ante timeout de red en compra NO reintenta el cobro y consulta /pagos-servicios/consulta', async () => {
    vi.spyOn(catalogService, 'getCatalog').mockResolvedValue(SAMPLE_PRODUCTS)

    const timeoutErr = new AxiosError('timeout', 'ECONNABORTED')
    const executeSpy = vi
      .spyOn(purchaseService, 'executePurchase')
      .mockRejectedValueOnce(timeoutErr)

    const verifySpy = vi
      .spyOn(purchaseService, 'verifyTransactionStatus')
      .mockResolvedValueOnce({
        idTransaccion: 'tx-timeout-1',
        idDocumento: 'DOC-RECOVERED',
        upc: 'U002',
        numeroCuenta: '****2384',
        idProducto: 101,
        idServicio: 1,
        referencia: '******5678',
        monto: 100,
        estado: 'PENDIENTE',
        mensaje: 'La transacción se encuentra en validación con el switch.',
        numAutorizacion: null,
        idTx: null,
        fecha: '2026-01-01T12:05:00Z',
      })

    renderAuthenticatedApp('/checkout/101')

    await screen.findByRole('heading', { name: /Confirmar Compra/i })
    fireEvent.change(screen.getByLabelText(/Número de teléfono/i), {
      target: { value: '5512345678' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Comprar' }))

    fireEvent.change(await screen.findByLabelText('PIN Transaccional'), {
      target: { value: '1234' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Confirmar y Pagar/i }))

    expect(
      await screen.findByRole('heading', { name: /Resultado de la Transacción/i }),
    ).toBeInTheDocument()
    expect(
      screen.getByText(/Tu comprobante de pago \(En proceso\) fue enviado correctamente/i),
    ).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /Aceptar/i }))

    expect(executeSpy).toHaveBeenCalledTimes(1)
    expect(verifySpy).toHaveBeenCalledTimes(1)
    expect(screen.getByTestId('result-status-badge')).toHaveTextContent('PENDIENTE')
  })

  it('muestra el historial de compras exitosas, paginación y modal de comprobante', async () => {
    vi.spyOn(historyService, 'getSuccessfulPurchases').mockResolvedValue({
      contenido: [
        {
          idTransaccion: 'tx-hist-1',
          referenciaEnmascarada: '******5678',
          monto: 150,
          fechaEnvio: '2026-01-02T15:30:00Z',
          autorizacionProveedor: 'FOLIO-777',
          idProducto: 101,
          descripcionProducto: 'Recarga Telcel $150',
          legend: 'Vigencia 30 días nacionales',
        },
      ],
      pagina: 0,
      tamano: 10,
      totalElementos: 1,
      totalPaginas: 2,
    })

    renderAuthenticatedApp('/historial')

    expect(await screen.findByText('Recarga Telcel $150')).toBeInTheDocument()
    expect(screen.getByText('Vigencia 30 días nacionales')).toBeInTheDocument()
    expect(screen.getByText('FOLIO-777')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /Ver comprobante/i }))
    expect(
      await screen.findByRole('heading', { name: /Detalle de Compra Exitosa/i }),
    ).toBeInTheDocument()
    expect(screen.getByText('tx-hist-1')).toBeInTheDocument()
    expect(screen.getAllByText('Vigencia 30 días nacionales').length).toBeGreaterThanOrEqual(2)

    fireEvent.click(screen.getByRole('button', { name: 'Cerrar' }))
    await waitFor(() => {
      expect(
        screen.queryByRole('heading', { name: /Detalle de Compra Exitosa/i }),
      ).not.toBeInTheDocument()
    })

    // Navegar a la siguiente página y actualizar
    fireEvent.click(screen.getByRole('button', { name: 'Siguiente' }))
    fireEvent.click(screen.getByRole('button', { name: 'Actualizar' }))
  })

  it('maneja rechazos HTTP 422 en compra mostrando insignia REVERSADA y opción de nueva operación', async () => {
    vi.spyOn(catalogService, 'getCatalog').mockResolvedValue(SAMPLE_PRODUCTS)

    const rejectedErr = new AxiosError('Unprocessable', 'ERR_BAD_REQUEST', undefined, {}, {
      status: 422,
      statusText: 'Unprocessable Entity',
      headers: {},
      config: {} as never,
      data: {
        status: 422,
        mensaje: 'Saldo insuficiente',
        datos: {
          idTransaccion: 'tx-rev-1',
          idDocumento: 'DOC-REV-1',
          upc: 'U99',
          numeroCuenta: '****2384',
          idProducto: 202,
          idServicio: 2,
          referencia: '****9999',
          monto: 250,
          estado: 'REVERSADA',
          mensaje: 'Fondos insuficientes, cargo reversado.',
          fecha: '2026-01-02T10:00:00Z',
        },
      },
    })

    vi.spyOn(purchaseService, 'executePurchase').mockRejectedValueOnce(rejectedErr)
    vi.spyOn(profileService, 'getAuthenticatedProfile').mockRejectedValueOnce(
      new Error('profile unavailable'),
    )
    vi.spyOn(profileService, 'getAuthenticatedAccounts').mockResolvedValueOnce([
      {
        id: 2,
        numeroCuenta: '9080777788889999',
        saldo: 500,
        estatus: 'ACTIVA',
        activa: true,
      },
    ])

    renderAuthenticatedApp('/checkout/202')
    await screen.findByRole('heading', { name: /Confirmar Compra/i })
    await waitFor(() => {
      expect(screen.getByLabelText(/Número de cuenta bancaria/i)).toHaveValue(
        '9080777788889999',
      )
    })

    // Probar validaciones de cuenta bancaria y formulario en Checkout
    fireEvent.change(screen.getByLabelText(/Número de cuenta bancaria/i), {
      target: { value: '123' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Comprar' }))
    expect(
      await screen.findByText(/número de cuenta debe tener entre 10 y 20 dígitos/i),
    ).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText(/Número de cuenta bancaria/i), {
      target: { value: '9080777788889999' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Comprar' }))
    expect(await screen.findByText(/número de teléfono válido de 10 dígitos/i)).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText(/Número de teléfono/i), {
      target: { value: '9988776655' },
    })
    fireEvent.change(screen.getByLabelText(/Monto a pagar/i), {
      target: { value: '250.00' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Comprar' }))

    // Probar validación de PIN corto
    fireEvent.change(await screen.findByLabelText('PIN Transaccional'), {
      target: { value: '12' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Confirmar y Pagar/i }))
    expect(await screen.findByText(/entre 4 y 6 dígitos/i)).toBeInTheDocument()

    // Enviar PIN válido
    fireEvent.change(screen.getByLabelText('PIN Transaccional'), {
      target: { value: '1234' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Confirmar y Pagar/i }))

    expect(await screen.findByTestId('result-status-badge')).toHaveTextContent('REVERSADA')
    fireEvent.click(screen.getByRole('button', { name: /Nueva operación/i }))
    expect(await screen.findByRole('heading', { name: /Confirmar Compra/i })).toBeInTheDocument()
  })
})
