package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.mongo.CatProductoDocument;
import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.model.response.HistorialCompraResponse;
import com.proyecto.servicios.model.response.HistorialPaginaResponse;
import com.proyecto.servicios.repositorys.mongo.CatProductoMongoRepository;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import com.proyecto.servicios.service.Impl.HistorialServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HistorialServiceTest {

    @Mock
    private TransaccionRepository transaccionRepository;
    @Mock
    private CatProductoMongoRepository catalogoRepository;

    private HistorialServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new HistorialServiceImpl(transaccionRepository, catalogoRepository);
    }

    private Transaccion transaccion(int idProducto, String monto) {
        return Transaccion.builder()
                .id(UUID.randomUUID())
                .idProducto(idProducto)
                .idServicio(1)
                .referenciaEnmascarada("****1234")
                .monto(new BigDecimal(monto))
                .estado(EstadoTransaccion.EXITOSA)
                .autorizacionProveedor("AUT-" + idProducto)
                .fechaEnvio(OffsetDateTime.parse("2026-01-01T10:00:00Z"))
                .build();
    }

    @Test
    @DisplayName("Consulta únicamente EXITOSA del usuario indicado, paginada y mapeada al DTO público")
    void consultaFiltradaYMapeada() {
        Transaccion tx = transaccion(101, "150.00");
        Page<Transaccion> pagina = new PageImpl<>(List.of(tx), PageRequest.of(0, 10), 1);
        when(transaccionRepository.findByCuentaClienteUsuarioIdOrderByFechaCreacionDesc(
                eq(7L), any(Pageable.class))).thenReturn(pagina);
        when(catalogoRepository.findByIdProducto(101)).thenReturn(Optional.of(
                CatProductoDocument.builder()
                        .idProducto(101)
                        .producto("Telcel $150")
                        .legend("Vigencia 30 días nacionales")
                        .build()));

        HistorialPaginaResponse resp = service.obtenerComprasExitosas(7L, 0, 10);

        assertEquals(1, resp.contenido().size());
        HistorialCompraResponse item = resp.contenido().get(0);
        assertEquals(tx.getId(), item.idTransaccion());
        assertEquals("****1234", item.referenciaEnmascarada());
        assertEquals(new BigDecimal("150.00"), item.monto());
        assertEquals(tx.getFechaEnvio(), item.fechaEnvio());
        assertEquals("AUT-101", item.autorizacionProveedor());
        assertEquals(101, item.idProducto());
        assertEquals("Telcel $150", item.descripcionProducto());
        assertEquals("Vigencia 30 días nacionales", item.legend());
        assertEquals(0, resp.pagina());
        assertEquals(10, resp.tamano());
        assertEquals(1, resp.totalElementos());
        assertEquals(1, resp.totalPaginas());
    }

    @Test
    @DisplayName("Solicita al repositorio la página y tamaño pedidos")
    void paginacionEnviadaAlRepositorio() {
        when(transaccionRepository.findByCuentaClienteUsuarioIdOrderByFechaCreacionDesc(
                any(), any(Pageable.class))).thenReturn(Page.empty());

        service.obtenerComprasExitosas(7L, 2, 25);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(transaccionRepository).findByCuentaClienteUsuarioIdOrderByFechaCreacionDesc(
                eq(7L), captor.capture());
        assertEquals(2, captor.getValue().getPageNumber());
        assertEquals(25, captor.getValue().getPageSize());
    }

    @Test
    @DisplayName("Un usuario sin compras recibe una lista vacía")
    void sinCompras() {
        when(transaccionRepository.findByCuentaClienteUsuarioIdOrderByFechaCreacionDesc(
                any(), any(Pageable.class))).thenReturn(Page.empty());

        HistorialPaginaResponse resp = service.obtenerComprasExitosas(99L, 0, 10);

        assertTrue(resp.contenido().isEmpty());
        assertEquals(0, resp.totalElementos());
        verifyNoInteractions(catalogoRepository);
    }

    @Test
    @DisplayName("Consulta el catálogo una sola vez por producto repetido")
    void catalogoUnaVezPorProducto() {
        Page<Transaccion> pagina = new PageImpl<>(
                List.of(transaccion(101, "10.00"), transaccion(101, "20.00"), transaccion(202, "30.00")));
        when(transaccionRepository.findByCuentaClienteUsuarioIdOrderByFechaCreacionDesc(
                any(), any(Pageable.class))).thenReturn(pagina);
        when(catalogoRepository.findByIdProducto(101)).thenReturn(Optional.of(
                CatProductoDocument.builder().producto("Producto A").build()));
        when(catalogoRepository.findByIdProducto(202)).thenReturn(Optional.empty());

        HistorialPaginaResponse resp = service.obtenerComprasExitosas(7L, 0, 10);

        verify(catalogoRepository, times(1)).findByIdProducto(101);
        verify(catalogoRepository, times(1)).findByIdProducto(202);
        assertEquals("Producto A", resp.contenido().get(1).descripcionProducto());
        assertEquals("Producto 202", resp.contenido().get(2).descripcionProducto());
    }

    @Test
    @DisplayName("Un producto con nombre en blanco usa la descripción por defecto")
    void nombreEnBlanco() {
        when(transaccionRepository.findByCuentaClienteUsuarioIdOrderByFechaCreacionDesc(
                any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(transaccion(5, "1.00"))));
        when(catalogoRepository.findByIdProducto(5)).thenReturn(Optional.of(
                CatProductoDocument.builder().producto("  ").build()));

        assertEquals("Producto 5", service.obtenerComprasExitosas(7L, 0, 10).contenido().get(0).descripcionProducto());
    }

    @Test
    @DisplayName("Paginación fuera de rango se rechaza sin consultar la base de datos")
    void paginacionInvalida() {
        assertThrows(IllegalArgumentException.class, () -> service.obtenerComprasExitosas(7L, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> service.obtenerComprasExitosas(7L, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> service.obtenerComprasExitosas(7L, 0, 51));

        verifyNoInteractions(transaccionRepository);
    }
}
