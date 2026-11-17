package com.proyecto.servicios.model.response;

import java.util.List;

public record HistorialPaginaResponse(
        List<HistorialCompraResponse> contenido,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas
) {
}
