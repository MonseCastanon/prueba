package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.SesionActiva;
import com.proyecto.servicios.enums.Plataforma;
import com.proyecto.servicios.exception.SesionActivaExistenteException;
import com.proyecto.servicios.repositorys.sf.SesionActivaRepository;
import com.proyecto.servicios.service.Impl.SesionServiceImpl;
import com.proyecto.servicios.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SesionServiceTest {

    private static final long VIGENCIA_MS = 3_600_000L;
    private static final Instant INICIO = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private SesionActivaRepository repository;

    private MutableClock clock;
    private SesionServiceImpl service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(INICIO);
        service = new SesionServiceImpl(repository, clock, VIGENCIA_MS);
    }

    private SesionActiva sesion(Plataforma plataforma, Instant creacion) {
        return SesionActiva.builder()
                .id(UUID.randomUUID()).usuarioId(1L).tokenHash("hash")
                .plataforma(plataforma).activa(true)
                .fechaCreacion(creacion).fechaUltimaActividad(creacion)
                .build();
    }

    @Test
    @DisplayName("verificarSinConflicto no hace nada si no hay sesión activa")
    void sinSesionNoHayConflicto() {
        when(repository.findByUsuarioIdAndActivaTrue(1L)).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.verificarSinConflicto(1L));
    }

    @Test
    @DisplayName("verificarSinConflicto lanza conflicto con plataforma y fecha de la sesión vigente")
    void sesionVigenteGeneraConflicto() {
        when(repository.findByUsuarioIdAndActivaTrue(1L)).thenReturn(Optional.of(sesion(Plataforma.MOBILE, INICIO)));

        SesionActivaExistenteException ex = assertThrows(SesionActivaExistenteException.class,
                () -> service.verificarSinConflicto(1L));

        assertEquals(Plataforma.MOBILE, ex.getPlataforma());
        assertEquals(INICIO, ex.getFecha());
        assertTrue(ex.getMessage().contains("MOBILE"));
    }

    @Test
    @DisplayName("Una sesión expirada se desactiva y no genera conflicto")
    void sesionExpiradaSeDesactiva() {
        SesionActiva vieja = sesion(Plataforma.WEB, INICIO);
        when(repository.findByUsuarioIdAndActivaTrue(1L)).thenReturn(Optional.of(vieja));
        clock.avanzar(Duration.ofMillis(VIGENCIA_MS + 1));

        assertDoesNotThrow(() -> service.verificarSinConflicto(1L));

        assertFalse(vieja.isActiva());
        verify(repository).saveAndFlush(vieja);
    }

    @Test
    @DisplayName("registrar persiste la sesión activa con datos truncados a los límites de columna")
    void registrarPersisteSesion() {
        when(repository.findByUsuarioIdAndActivaTrue(1L)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(SesionActiva.class))).thenAnswer(inv -> inv.getArgument(0));
        UUID id = UUID.randomUUID();

        service.registrar(id, 1L, "h".repeat(64), Plataforma.WEB, "x".repeat(400), "i".repeat(60));

        ArgumentCaptor<SesionActiva> captor = ArgumentCaptor.forClass(SesionActiva.class);
        verify(repository).saveAndFlush(captor.capture());
        SesionActiva guardada = captor.getValue();
        assertEquals(id, guardada.getId());
        assertEquals(1L, guardada.getUsuarioId());
        assertEquals(Plataforma.WEB, guardada.getPlataforma());
        assertTrue(guardada.isActiva());
        assertEquals(INICIO, guardada.getFechaCreacion());
        assertEquals(INICIO, guardada.getFechaUltimaActividad());
        assertEquals(255, guardada.getDispositivoInfo().length());
        assertEquals(45, guardada.getIpOrigen().length());
    }

    @Test
    @DisplayName("registrar rechaza si ya existe una sesión vigente y no guarda nada")
    void registrarConConflictoNoGuarda() {
        when(repository.findByUsuarioIdAndActivaTrue(1L)).thenReturn(Optional.of(sesion(Plataforma.MOBILE, INICIO)));

        assertThrows(SesionActivaExistenteException.class,
                () -> service.registrar(UUID.randomUUID(), 1L, "h", Plataforma.WEB, "ua", "127.0.0.1"));

        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("invalidarSesionesPrevias delega en el repositorio")
    void invalidarSesionesPrevias() {
        service.invalidarSesionesPrevias(7L);

        verify(repository).deshabilitarSesionesPrevias(7L);
    }

    @Test
    @DisplayName("invalidar desactiva la sesión asociada al hash")
    void invalidarDesactiva() {
        SesionActiva activa = sesion(Plataforma.WEB, INICIO);
        when(repository.findByTokenHashAndActivaTrue("hash")).thenReturn(Optional.of(activa));

        service.invalidar("hash");

        assertFalse(activa.isActiva());
        verify(repository).save(activa);
    }

    @Test
    @DisplayName("invalidar ignora hashes desconocidos")
    void invalidarDesconocido() {
        when(repository.findByTokenHashAndActivaTrue("x")).thenReturn(Optional.empty());

        service.invalidar("x");

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("validarSesion devuelve false si el hash no corresponde a una sesión activa")
    void validarSesionInexistente() {
        when(repository.findByTokenHashAndActivaTrue("x")).thenReturn(Optional.empty());

        assertFalse(service.validarSesion("x"));
    }

    @Test
    @DisplayName("validarSesion devuelve true y actualiza la última actividad")
    void validarSesionVigente() {
        SesionActiva activa = sesion(Plataforma.WEB, INICIO);
        when(repository.findByTokenHashAndActivaTrue("hash")).thenReturn(Optional.of(activa));
        clock.avanzar(Duration.ofMinutes(5));

        assertTrue(service.validarSesion("hash"));

        assertEquals(INICIO.plus(Duration.ofMinutes(5)), activa.getFechaUltimaActividad());
        verify(repository).save(activa);
    }

    @Test
    @DisplayName("validarSesion devuelve false y desactiva una sesión expirada")
    void validarSesionExpirada() {
        SesionActiva activa = sesion(Plataforma.WEB, INICIO);
        when(repository.findByTokenHashAndActivaTrue("hash")).thenReturn(Optional.of(activa));
        clock.avanzar(Duration.ofMillis(VIGENCIA_MS + 1));

        assertFalse(service.validarSesion("hash"));

        assertFalse(activa.isActiva());
        verify(repository).save(activa);
    }
}
