package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.sf.SesionActiva;
import com.proyecto.servicios.enums.Plataforma;
import com.proyecto.servicios.exception.SesionActivaExistenteException;
import com.proyecto.servicios.repositorys.sf.SesionActivaRepository;
import com.proyecto.servicios.service.SesionService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class SesionServiceImpl implements SesionService {

    private static final int MAX_DISPOSITIVO = 255;
    private static final int MAX_IP = 45;

    private final SesionActivaRepository sesionRepository;
    private final Clock clock;
    private final long duracionSesionMs;

    public SesionServiceImpl(SesionActivaRepository sesionRepository,
                             Clock clock,
                             @Value("${jwt.expiration-ms:86400000}") long duracionSesionMs) {
        this.sesionRepository = sesionRepository;
        this.clock = clock;
        this.duracionSesionMs = duracionSesionMs;
    }

    @Override
    @Transactional
    public void verificarSinConflicto(Long usuarioId) {
        buscarVigente(usuarioId).ifPresent(sesion -> {
            throw new SesionActivaExistenteException(sesion.getPlataforma(), sesion.getFechaCreacion());
        });
    }

    @Override
    @Transactional
    public SesionActiva registrar(UUID sesionId, Long usuarioId, String tokenHash, Plataforma plataforma,
                                  String dispositivoInfo, String ipOrigen) {
        verificarSinConflicto(usuarioId);
        Instant ahora = clock.instant();
        SesionActiva sesion = SesionActiva.builder()
                .id(sesionId)
                .usuarioId(usuarioId)
                .tokenHash(tokenHash)
                .plataforma(plataforma)
                .dispositivoInfo(StringUtils.abbreviate(dispositivoInfo, MAX_DISPOSITIVO))
                .ipOrigen(StringUtils.truncate(ipOrigen, MAX_IP))
                .activa(true)
                .fechaCreacion(ahora)
                .fechaUltimaActividad(ahora)
                .build();
        return sesionRepository.saveAndFlush(sesion);
    }

    @Override
    @Transactional
    public void invalidarSesionesPrevias(Long usuarioId) {
        sesionRepository.deshabilitarSesionesPrevias(usuarioId);
    }

    @Override
    @Transactional
    public void invalidar(String tokenHash) {
        sesionRepository.findByTokenHashAndActivaTrue(tokenHash).ifPresent(sesion -> {
            sesion.setActiva(false);
            sesionRepository.save(sesion);
        });
    }

    @Override
    @Transactional
    public boolean validarSesion(String tokenHash) {
        Optional<SesionActiva> encontrada = sesionRepository.findByTokenHashAndActivaTrue(tokenHash);
        if (encontrada.isEmpty()) {
            return false;
        }
        SesionActiva sesion = encontrada.get();
        if (estaExpirada(sesion)) {
            sesion.setActiva(false);
            sesionRepository.save(sesion);
            return false;
        }
        sesion.setFechaUltimaActividad(clock.instant());
        sesionRepository.save(sesion);
        return true;
    }

    private Optional<SesionActiva> buscarVigente(Long usuarioId) {
        Optional<SesionActiva> encontrada = sesionRepository.findByUsuarioIdAndActivaTrue(usuarioId);
        if (encontrada.isPresent() && estaExpirada(encontrada.get())) {
            SesionActiva expirada = encontrada.get();
            expirada.setActiva(false);
            sesionRepository.saveAndFlush(expirada);
            return Optional.empty();
        }
        return encontrada;
    }

    private boolean estaExpirada(SesionActiva sesion) {
        return sesion.getFechaCreacion().plusMillis(duracionSesionMs).isBefore(clock.instant());
    }
}
