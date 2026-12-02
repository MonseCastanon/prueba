package com.proyecto.servicios.model.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Proyección pública de una compra exitosa: no expone datos internos de auditoría de la entidad.
 */
public record HistorialCompraResponse(
        UUID idTransaccion,
        String referenciaEnmascarada,
        BigDecimal monto,
        OffsetDateTime fechaEnvio,
        String autorizacionProveedor,
        Integer idProducto,
        String descripcionProducto,
        String estado,
        String legend
) {
    public HistorialCompraResponse(
            UUID idTransaccion,
            String referenciaEnmascarada,
            BigDecimal monto,
            OffsetDateTime fechaEnvio,
            String autorizacionProveedor,
            Integer idProducto,
            String descripcionProducto
    ) {
        this(idTransaccion, referenciaEnmascarada, monto, fechaEnvio, autorizacionProveedor, idProducto, descripcionProducto, "EXITOSA", null);
    }

    public HistorialCompraResponse(
            UUID idTransaccion,
            String referenciaEnmascarada,
            BigDecimal monto,
            OffsetDateTime fechaEnvio,
            String autorizacionProveedor,
            Integer idProducto,
            String descripcionProducto,
            String estado
    ) {
        this(idTransaccion, referenciaEnmascarada, monto, fechaEnvio, autorizacionProveedor, idProducto, descripcionProducto, estado, null);
    }
}
