package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.SesionActiva;
import com.proyecto.servicios.enums.Plataforma;

import java.util.UUID;

/**
 * Ciclo de vida de {@link SesionActiva}: crear, invalidar, buscar y verificar validez.
 */
public interface SesionService {

    /**
     * @throws com.proyecto.servicios.exception.SesionActivaExistenteException si el usuario ya tiene una sesión vigente
     */
    void verificarSinConflicto(Long usuarioId);

    SesionActiva registrar(UUID sesionId, Long usuarioId, String tokenHash, Plataforma plataforma,
                           String dispositivoInfo, String ipOrigen);

    void invalidarSesionesPrevias(Long usuarioId);

    void invalidar(String tokenHash);

    /**
     * Indica si el token (por su hash) pertenece a una sesión activa y vigente; registra la actividad.
     */
    boolean validarSesion(String tokenHash);
}
