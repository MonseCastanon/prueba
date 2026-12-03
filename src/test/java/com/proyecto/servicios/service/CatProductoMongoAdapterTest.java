package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.mongo.CatProductoDocument;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatProductoMongoAdapterTest {

    @Mock
    private MongoTemplate mongoTemplate;

    private CatProductoMongoAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new CatProductoMongoAdapter(mongoTemplate, "cat_products");
    }

    @Test
    @DisplayName("Mapea documentos de cat_products con IDs como String, precio Double y status ACTIVE")
    void mapeaEsquemaCatProducts() {
        Document raw = new Document()
                .append("_id", "abc123")
                .append("idProducto", "14308")
                .append("idServicio", "2284")
                .append("servicio", "ABIB")
                .append("producto", "ABIB 150")
                .append("precio", 150.0)
                .append("idCatTipoServicio", "13")
                .append("tipoFront", "1")
                .append("hasDigitoVerificador", false)
                .append("showAyuda", "true")
                .append("tipoReferencia", "a")
                .append("legend", "Leyenda prueba")
                .append("status", "ACTIVE");

        Document inactivo = new Document()
                .append("idProducto", "99999")
                .append("producto", "Inactivo")
                .append("status", "INACTIVE");

        when(mongoTemplate.findAll(Document.class, "cat_products"))
                .thenReturn(List.of(raw, inactivo));

        List<CatProductoDocument> activos = adapter.findAllActivos();

        assertEquals(1, activos.size());
        CatProductoDocument mapped = activos.get(0);
        assertEquals(14308, mapped.getIdProducto());
        assertEquals(2284, mapped.getIdServicio());
        assertEquals(13, mapped.getIdCatTipoServicio());
        assertEquals(1, mapped.getTipoFront());
        assertEquals("150.00", mapped.getPrecio());
        assertEquals("ABIB 150", mapped.getProducto());
        assertTrue(mapped.getActivo());
        assertFalse(mapped.getHasDigitoVerificador());
        assertTrue(mapped.getShowAyuda());
    }

    @Test
    @DisplayName("Fallback a catalogo_productos con nombreProducto y precio BigDecimal")
    void fallbackACatalogoProductos() {
        Document raw = new Document()
                .append("idProducto", 101)
                .append("idServicio", 1)
                .append("nombreProducto", "Recarga 100")
                .append("precio", new BigDecimal("100"))
                .append("activo", true);

        when(mongoTemplate.findAll(Document.class, "cat_products")).thenReturn(List.of());
        when(mongoTemplate.findAll(Document.class, "cat_productos")).thenReturn(List.of());
        when(mongoTemplate.findAll(Document.class, "catalogo_productos")).thenReturn(List.of(raw));

        List<CatProductoDocument> activos = adapter.findAllActivos();

        assertEquals(1, activos.size());
        assertEquals("Recarga 100", activos.get(0).getProducto());
        assertEquals("100.00", activos.get(0).getPrecio());
    }

    @Test
    @DisplayName("Busca por idProducto soportando coincidencias tanto String como Integer")
    void buscaPorIdProducto() {
        Document raw = new Document()
                .append("idProducto", "14308")
                .append("idServicio", "2284")
                .append("producto", "ABIB 150")
                .append("status", "ACTIVE");

        when(mongoTemplate.findOne(any(Query.class), eq(Document.class), eq("cat_products")))
                .thenReturn(raw);

        Optional<CatProductoDocument> encontrado = adapter.findByIdProducto(14308);

        assertTrue(encontrado.isPresent());
        assertEquals(14308, encontrado.get().getIdProducto());
        assertTrue(adapter.findByIdProducto(null).isEmpty());
    }

    @Test
    @DisplayName("Retorna vacío cuando ninguna colección contiene documentos activos")
    void retornaVacioSiNoHayDocumentos() {
        when(mongoTemplate.findAll(eq(Document.class), anyString())).thenReturn(List.of());
        assertTrue(adapter.findAllActivos().isEmpty());
    }
}
