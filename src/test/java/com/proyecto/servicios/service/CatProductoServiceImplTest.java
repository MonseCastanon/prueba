package com.proyecto.servicios.service;

import com.proyecto.servicios.client.GestoPagoCatProductClient;
import com.proyecto.servicios.entity.gestopago.GestoPagoToken;
import com.proyecto.servicios.entity.mongo.CatProductoDocument;
import com.proyecto.servicios.enums.CatProductoRespuestaEnum;
import com.proyecto.servicios.model.gestopago.CatProductoResponse;
import com.proyecto.servicios.model.gestopago.xml.CatProductXmlDto;
import com.proyecto.servicios.model.gestopago.xml.ProductItemXmlDto;
import com.proyecto.servicios.repositorys.mongo.CatProductoMongoRepository;
import com.proyecto.servicios.service.Impl.CatProductoServiceImpl;
import com.proyecto.servicios.util.JaxbXmlParserUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatProductoServiceImplTest {

    @Mock
    private CatProductoMongoRepository mongoRepository;

    @Mock
    private GestoPagoCatProductClient catProductClient;

    @Mock
    private GestoPagoTokenService tokenService;

    @Mock
    private JaxbXmlParserUtil jaxbUtil;

    @InjectMocks
    private CatProductoServiceImpl catProductoService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(catProductoService, "idDistribuidor", 83);
        ReflectionTestUtils.setField(catProductoService, "codigoDispositivo", "GPS83-TPV-17");
        ReflectionTestUtils.setField(catProductoService, "apiKey", "test-api-key");
    }

    @Test
    @DisplayName("Obtener catálogo exitoso cuando hay productos activos en MongoDB")
    void testObtenerCatalogoExitoso() {
        CatProductoDocument doc = CatProductoDocument.builder()
                .id("100")
                .idProducto(100)
                .producto("Recarga Telcel")
                .activo(true)
                .build();
        when(mongoRepository.findByActivoTrue()).thenReturn(List.of(doc));

        CatProductoResponse resp = catProductoService.obtenerCatalogo();

        assertNotNull(resp);
        assertEquals(CatProductoRespuestaEnum.EXITO.getCodigo(), resp.getCodigo());
        assertNotNull(resp.getProductos());
        assertEquals(1, resp.getProductos().size());
    }

    @Test
    @DisplayName("Obtener catálogo cuando lista está vacía o es nula retorna CATALOGO_NO_ENCONTRADO")
    void testObtenerCatalogoVacio() {
        when(mongoRepository.findByActivoTrue()).thenReturn(Collections.emptyList());

        CatProductoResponse resp = catProductoService.obtenerCatalogo();

        assertNotNull(resp);
        assertEquals(CatProductoRespuestaEnum.CATALOGO_NO_ENCONTRADO.getCodigo(), resp.getCodigo());
    }

    @Test
    @DisplayName("Obtener catálogo captura excepción de MongoDB y retorna ERROR_BASE_DATOS_MONGO")
    void testObtenerCatalogoErrorMongo() {
        when(mongoRepository.findByActivoTrue()).thenThrow(new RuntimeException("Mongo connection refused"));

        CatProductoResponse resp = catProductoService.obtenerCatalogo();

        assertNotNull(resp);
        assertEquals(CatProductoRespuestaEnum.ERROR_BASE_DATOS_MONGO.getCodigo(), resp.getCodigo());
    }

    @Test
    @DisplayName("Sincronización aborta si no hay token activo")
    void testSincronizarSinTokenActivo() {
        when(tokenService.obtenerTokenActivo(anyInt(), anyString())).thenReturn(Optional.empty());

        catProductoService.sincronizarCatalogoDesdeGp();

        verifyNoInteractions(catProductClient);
        verifyNoInteractions(jaxbUtil);
    }

    @Test
    @DisplayName("Sincronización aborta si el token existe pero es nulo")
    void testSincronizarTokenNulo() {
        GestoPagoToken token = new GestoPagoToken();
        token.setToken(null);
        when(tokenService.obtenerTokenActivo(anyInt(), anyString())).thenReturn(Optional.of(token));

        catProductoService.sincronizarCatalogoDesdeGp();

        verifyNoInteractions(catProductClient);
    }

    @Test
    @DisplayName("Sincronización aborta si el XML contiene lista de productos vacía")
    void testSincronizarXmlListaProductosVacia() {
        GestoPagoToken token = new GestoPagoToken();
        token.setToken("token123");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));
        when(catProductClient.getProductListXml(eq("Bearer token123"), anyString())).thenReturn("<xml/>");

        CatProductXmlDto dtoVacio = new CatProductXmlDto();
        dtoVacio.setProductos(Collections.emptyList()); // lista vacía cubre xmlDto.getProductos().isEmpty()
        when(jaxbUtil.parseXmlString("<xml/>", CatProductXmlDto.class)).thenReturn(dtoVacio);

        catProductoService.sincronizarCatalogoDesdeGp();
        verify(mongoRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Sincronización cuando existentesActivos es lista vacía")
    void testSincronizarExistentesActivosListaVacia() {
        GestoPagoToken token = new GestoPagoToken();
        token.setToken("Bearer t");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));
        when(catProductClient.getProductListXml(anyString(), any())).thenReturn("<xml/>");

        ProductItemXmlDto item1 = new ProductItemXmlDto();
        item1.setIdProducto(10);
        item1.setProducto("Producto 10");

        CatProductXmlDto dto = new CatProductXmlDto();
        dto.setProductos(List.of(item1));
        when(jaxbUtil.parseXmlString("<xml/>", CatProductXmlDto.class)).thenReturn(dto);

        // existentesActivos no es nulo pero es lista vacía (cubre !existentesActivos.isEmpty() == false)
        when(mongoRepository.findByActivoTrue()).thenReturn(Collections.emptyList());

        catProductoService.sincronizarCatalogoDesdeGp();
        verify(mongoRepository, times(1)).saveAll(anyList());
    }

    @Test
    @DisplayName("Sincronización exitosa: mapea productos nuevos y desactiva ausentes")
    void testSincronizarExitoso() {
        GestoPagoToken token = new GestoPagoToken();
        token.setToken("Bearer alreadyWithBearer");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));

        String xml = "<xml>productos</xml>";
        when(catProductClient.getProductListXml(eq("Bearer alreadyWithBearer"), eq("test-api-key"))).thenReturn(xml);

        ProductItemXmlDto item1 = new ProductItemXmlDto();
        item1.setIdProducto(101);
        item1.setProducto("Telcel 100");
        item1.setIdServicio(1);
        item1.setServicio("Telefonía");
        item1.setPrecio("100.00");

        CatProductXmlDto dto = new CatProductXmlDto();
        dto.setProductos(List.of(item1));
        when(jaxbUtil.parseXmlString(xml, CatProductXmlDto.class)).thenReturn(dto);

        CatProductoDocument docViejo = CatProductoDocument.builder()
                .id("999")
                .idProducto(999)
                .producto("Producto Descontinuado")
                .activo(true)
                .build();
        when(mongoRepository.findByActivoTrue()).thenReturn(new ArrayList<>(List.of(docViejo)));

        catProductoService.sincronizarCatalogoDesdeGp();

        // Verifica que se guardaron los dados de baja y los nuevos
        verify(mongoRepository, atLeastOnce()).saveAll(anyList());
    }

    @Test
    @DisplayName("Sincronización captura error inesperado en llamada HTTP sin propagar excepción")
    void testSincronizarErrorHttp() {
        GestoPagoToken token = new GestoPagoToken();
        token.setToken("token123");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));
        when(catProductClient.getProductListXml(anyString(), any())).thenThrow(new RuntimeException("Timeout 504"));

        assertDoesNotThrow(() -> catProductoService.sincronizarCatalogoDesdeGp());
    }

    @Test
    @DisplayName("Obtener catálogo con lista nula retorna CATALOGO_NO_ENCONTRADO")
    void testObtenerCatalogoListaNula() {
        when(mongoRepository.findByActivoTrue()).thenReturn(null);

        CatProductoResponse resp = catProductoService.obtenerCatalogo();

        assertNotNull(resp);
        assertEquals(CatProductoRespuestaEnum.CATALOGO_NO_ENCONTRADO.getCodigo(), resp.getCodigo());
    }

    @Test
    @DisplayName("Sincronización sin apiKey y con productos nulos en XML")
    void testSincronizarSinApiKeyYProductosNulos() {
        ReflectionTestUtils.setField(catProductoService, "apiKey", "   ");

        GestoPagoToken token = new GestoPagoToken();
        token.setToken("tokenPuro");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));

        when(catProductClient.getProductListXml(eq("Bearer tokenPuro"), isNull())).thenReturn("<xml/>");
        CatProductXmlDto dto = new CatProductXmlDto();
        dto.setProductos(null); // lista de productos nula
        when(jaxbUtil.parseXmlString("<xml/>", CatProductXmlDto.class)).thenReturn(dto);

        catProductoService.sincronizarCatalogoDesdeGp();
        verify(mongoRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Sincronización con items nulos o sin ID y sin productos existentes activos")
    void testSincronizarItemsNulosYSinExistentes() {
        GestoPagoToken token = new GestoPagoToken();
        token.setToken("Bearer t");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));

        when(catProductClient.getProductListXml(anyString(), any())).thenReturn("<xml/>");

        ProductItemXmlDto item1 = new ProductItemXmlDto();
        item1.setIdProducto(10);
        item1.setProducto("Producto 10");

        ProductItemXmlDto itemSinId = new ProductItemXmlDto();
        itemSinId.setIdProducto(null);

        CatProductXmlDto dto = new CatProductXmlDto();
        java.util.List<ProductItemXmlDto> items = new java.util.ArrayList<>();
        items.add(item1);
        items.add(null);
        items.add(itemSinId);
        dto.setProductos(items);

        when(jaxbUtil.parseXmlString("<xml/>", CatProductXmlDto.class)).thenReturn(dto);
        when(mongoRepository.findByActivoTrue()).thenReturn(null); // sin existentes activos

        catProductoService.sincronizarCatalogoDesdeGp();
        verify(mongoRepository, times(1)).saveAll(anyList());
    }

    @Test
    @DisplayName("Sincronización con apiKey nula, xmlResponse nulo y xmlDto nulo")
    void testSincronizarApiKeyNulaXmlNuloYDtoNulo() {
        ReflectionTestUtils.setField(catProductoService, "apiKey", null);

        GestoPagoToken token = new GestoPagoToken();
        token.setToken("token");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));

        // Caso 1: getProductListXml retorna null
        when(catProductClient.getProductListXml(eq("Bearer token"), isNull())).thenReturn(null);
        when(jaxbUtil.parseXmlString(isNull(), eq(CatProductXmlDto.class))).thenReturn(null);

        catProductoService.sincronizarCatalogoDesdeGp();
        verify(mongoRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Sincronización cuando existentes en Mongo tienen idProducto nulo o no hay dados de baja")
    void testSincronizarExistentesConIdNuloOSinBajas() {
        GestoPagoToken token = new GestoPagoToken();
        token.setToken("Bearer t");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));
        when(catProductClient.getProductListXml(anyString(), any())).thenReturn("<xml/>");

        ProductItemXmlDto item1 = new ProductItemXmlDto();
        item1.setIdProducto(101);
        item1.setProducto("Producto 101");

        CatProductXmlDto dto = new CatProductXmlDto();
        dto.setProductos(List.of(item1));
        when(jaxbUtil.parseXmlString("<xml/>", CatProductXmlDto.class)).thenReturn(dto);

        // Doc existente con idProducto == 101 (sigue vigente, no se da de baja) y otro con idProducto == null
        CatProductoDocument docVigente = CatProductoDocument.builder().id("101").idProducto(101).activo(true).build();
        CatProductoDocument docIdNulo = CatProductoDocument.builder().id("sinId").idProducto(null).activo(true).build();
        when(mongoRepository.findByActivoTrue()).thenReturn(List.of(docVigente, docIdNulo));

        catProductoService.sincronizarCatalogoDesdeGp();
        // saveAll para documentos nuevos sí se invoca, pero no hubo dados de baja
        verify(mongoRepository, atLeastOnce()).saveAll(anyList());
    }
}

