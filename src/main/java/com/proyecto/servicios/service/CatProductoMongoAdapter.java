package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.mongo.CatProductoDocument;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Adaptador tolerante a esquemas para leer el catálogo de productos desde MongoDB Atlas,
 * compatible tanto con la colección nueva {@code cat_products} (donde {@code idProducto},
 * {@code idServicio} y {@code tipoFront} pueden ser String, {@code precio} Double y
 * {@code status="ACTIVE"}) como con {@code cat_productos} ({@code activo=true}) o
 * {@code catalogo_productos}.
 */
@Component
public class CatProductoMongoAdapter {

    private static final Logger log = LoggerFactory.getLogger(CatProductoMongoAdapter.class);
    private static final List<String> FALLBACK_COLLECTIONS = List.of(
            "cat_products",
            "cat_productos",
            "catalogo_productos"
    );

    private final MongoTemplate mongoTemplate;
    private final String primaryCollection;

    public CatProductoMongoAdapter(
            MongoTemplate mongoTemplate,
            @Value("${gestopago.mongo.collection:cat_products}") String primaryCollection) {
        this.mongoTemplate = mongoTemplate;
        this.primaryCollection = primaryCollection;
    }

    public List<CatProductoDocument> findAllActivos() {
        for (String collection : resolverColecciones()) {
            List<Document> rawDocs = mongoTemplate.findAll(Document.class, collection);
            if (rawDocs == null || rawDocs.isEmpty()) {
                continue;
            }
            List<CatProductoDocument> activos = new ArrayList<>();
            for (Document doc : rawDocs) {
                CatProductoDocument mapped = mapDocument(doc);
                if (mapped != null && Boolean.TRUE.equals(mapped.getActivo()) && mapped.getIdProducto() != null) {
                    activos.add(mapped);
                }
            }
            if (!activos.isEmpty()) {
                log.debug("Catálogo leído desde colección MongoDB '{}': {} productos activos", collection, activos.size());
                return activos;
            }
        }
        return List.of();
    }

    public Optional<CatProductoDocument> findByIdProducto(Integer idProducto) {
        if (idProducto == null) {
            return Optional.empty();
        }
        Query query = new Query(new Criteria().orOperator(
                Criteria.where("idProducto").is(idProducto),
                Criteria.where("idProducto").is(String.valueOf(idProducto))
        ));
        for (String collection : resolverColecciones()) {
            Document raw = mongoTemplate.findOne(query, Document.class, collection);
            if (raw != null) {
                CatProductoDocument mapped = mapDocument(raw);
                if (mapped != null) {
                    return Optional.of(mapped);
                }
            }
        }
        return Optional.empty();
    }

    private Set<String> resolverColecciones() {
        Set<String> cols = new LinkedHashSet<>();
        if (primaryCollection != null && !primaryCollection.isBlank()) {
            cols.add(primaryCollection.trim());
        }
        cols.addAll(FALLBACK_COLLECTIONS);
        return cols;
    }

    static CatProductoDocument mapDocument(Document doc) {
        if (doc == null) {
            return null;
        }
        Integer idProducto = parseInteger(doc.get("idProducto"));
        Integer idServicio = parseInteger(doc.get("idServicio"));
        Integer idCatTipoServicio = parseInteger(doc.get("idCatTipoServicio"));
        Integer tipoFront = parseInteger(doc.get("tipoFront"));

        String nombreProducto = firstNonBlank(
                asString(doc.get("producto")),
                asString(doc.get("nombreProducto"))
        );
        String idStr = doc.get("_id") != null
                ? String.valueOf(doc.get("_id"))
                : (idProducto != null ? String.valueOf(idProducto) : null);

        return CatProductoDocument.builder()
                .id(idStr)
                .idProducto(idProducto)
                .producto(nombreProducto)
                .idServicio(idServicio)
                .servicio(asString(doc.get("servicio")))
                .idCatTipoServicio(idCatTipoServicio)
                .tipoFront(tipoFront)
                .tipoReferencia(asString(doc.get("tipoReferencia")))
                .precio(parsePrecio(doc.get("precio")))
                .hasDigitoVerificador(parseBoolean(doc.get("hasDigitoVerificador")))
                .showAyuda(parseBoolean(doc.get("showAyuda")))
                .legend(asString(doc.get("legend")))
                .activo(resolverActivo(doc))
                .build();
    }

    private static Boolean resolverActivo(Document doc) {
        Object activoObj = doc.get("activo");
        if (activoObj != null) {
            return parseBoolean(activoObj);
        }
        String status = asString(doc.get("status"));
        if (status != null) {
            String upper = status.trim().toUpperCase(Locale.ROOT);
            return "ACTIVE".equals(upper) || "ACTIVO".equals(upper) || "TRUE".equals(upper) || "1".equals(upper);
        }
        return Boolean.TRUE;
    }

    private static Integer parseInteger(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof Number num) {
            return num.intValue();
        }
        String str = String.valueOf(val).trim();
        if (str.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(str);
        } catch (NumberFormatException ex) {
            try {
                return new BigDecimal(str).intValue();
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
    }

    private static Boolean parseBoolean(Object val) {
        if (val == null) {
            return Boolean.FALSE;
        }
        if (val instanceof Boolean b) {
            return b;
        }
        String str = String.valueOf(val).trim().toLowerCase(Locale.ROOT);
        return "true".equals(str) || "1".equals(str) || "si".equals(str) || "yes".equals(str);
    }

    private static String parsePrecio(Object val) {
        if (val == null) {
            return "0.00";
        }
        if (val instanceof BigDecimal bd) {
            return bd.setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        if (val instanceof Number num) {
            return BigDecimal.valueOf(num.doubleValue()).setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        String str = String.valueOf(val).trim();
        return str.isEmpty() ? "0.00" : str;
    }

    private static String asString(Object val) {
        if (val == null) {
            return null;
        }
        String str = String.valueOf(val).trim();
        return str.isEmpty() ? null : str;
    }

    private static String firstNonBlank(String primary, String fallback) {
        return primary != null && !primary.isBlank() ? primary : fallback;
    }
}
