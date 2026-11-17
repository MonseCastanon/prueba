package com.proyecto.servicios.service;

import com.proyecto.servicios.model.response.HistorialPaginaResponse;

public interface HistorialService {

    /**
     * Compras con estado EXITOSA del usuario indicado, más recientes primero.
     * El usuario siempre proviene del contexto de seguridad, nunca de un parámetro de la petición.
     */
    HistorialPaginaResponse obtenerComprasExitosas(Long usuarioId, int pagina, int tamano);
}
