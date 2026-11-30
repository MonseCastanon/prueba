package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.CodigoOtp;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.exception.OtpInvalidoException;
import com.proyecto.servicios.exception.TooManyRequestsException;
import com.proyecto.servicios.repositorys.sf.CodigoOtpRepository;
import com.proyecto.servicios.service.Impl.DosFactoresServiceImpl;
import com.proyecto.servicios.support.MutableClock;
import com.proyecto.servicios.util.OtpHasher;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DosFactoresServiceTest {

    private static final Instant INICIO = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private CodigoOtpRepository repository;

    @Mock
    private OtpCorreoService correoService;

    private final OtpHasher hasher = new OtpHasher("secreto-de-pruebas-para-otp-0123456789");
    private MutableClock clock;
    private DosFactoresServiceImpl service;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(INICIO);
        service = new DosFactoresServiceImpl(repository, correoService, hasher, clock);
        usuario = new Usuario();
        usuario.setId(5L);
        usuario.setCorreo("ana@empresa.com");
    }

    private CodigoOtp otp(String codigo, int intentos, Instant creacion) {
        return CodigoOtp.builder()
                .usuarioId(5L)
                .codigoHash(hasher.hash(codigo))
                .intentosFallidos(intentos)
                .utilizado(false)
                .fechaCreacion(creacion)
                .fechaExpiracion(creacion.plus(Duration.ofMinutes(3)))
                .build();
    }

    private void otpPendiente(CodigoOtp otp) {
        when(repository.findFirstByUsuarioIdAndUtilizadoFalseOrderByFechaCreacionDesc(5L))
                .thenReturn(Optional.of(otp));
    }

    @Test
    @DisplayName("generarYEnviar guarda solo el hash, expira en 3 minutos y envía el código por correo")
    void generaYEnvia() {
        service.generarYEnviar(usuario);

        ArgumentCaptor<CodigoOtp> guardado = ArgumentCaptor.forClass(CodigoOtp.class);
        ArgumentCaptor<String> codigoEnviado = ArgumentCaptor.forClass(String.class);
        verify(repository).invalidarPendientes(5L);
        verify(repository).save(guardado.capture());
        verify(correoService).enviarCodigo(eq("ana@empresa.com"), codigoEnviado.capture(), eq(3L));

        assertTrue(codigoEnviado.getValue().matches("\\d{6}"));
        assertEquals(hasher.hash(codigoEnviado.getValue()), guardado.getValue().getCodigoHash());
        assertNotEquals(codigoEnviado.getValue(), guardado.getValue().getCodigoHash());
        assertEquals(64, guardado.getValue().getCodigoHash().length());
        assertEquals(INICIO.plus(Duration.ofMinutes(3)), guardado.getValue().getFechaExpiracion());
        assertEquals(0, guardado.getValue().getIntentosFallidos());
        assertFalse(guardado.getValue().isUtilizado());
    }

    @Test
    @DisplayName("Los códigos generados siempre tienen 6 dígitos")
    void codigosDeSeisDigitos() {
        ArgumentCaptor<String> codigos = ArgumentCaptor.forClass(String.class);

        for (int i = 0; i < 50; i++) {
            service.generarYEnviar(usuario);
        }

        verify(correoService, times(50)).enviarCodigo(anyString(), codigos.capture(), anyLong());
        codigos.getAllValues().forEach(c -> assertTrue(c.matches("\\d{6}"), c));
    }

    @Test
    @DisplayName("reenviar dentro de los 60 segundos responde 429 y no envía correo")
    void reenviarAntesDelBloqueo() {
        when(repository.findFirstByUsuarioIdOrderByFechaCreacionDesc(5L))
                .thenReturn(Optional.of(otp("111111", 0, INICIO)));
        clock.avanzar(Duration.ofSeconds(59));

        assertThrows(TooManyRequestsException.class, () -> service.reenviar(usuario));

        verifyNoInteractions(correoService);
    }

    @Test
    @DisplayName("reenviar pasados los 60 segundos genera un nuevo código")
    void reenviarTrasElBloqueo() {
        when(repository.findFirstByUsuarioIdOrderByFechaCreacionDesc(5L))
                .thenReturn(Optional.of(otp("111111", 0, INICIO)));
        clock.avanzar(Duration.ofSeconds(60));

        service.reenviar(usuario);

        verify(correoService).enviarCodigo(eq("ana@empresa.com"), anyString(), eq(3L));
    }

    @Test
    @DisplayName("reenviar sin códigos previos genera uno nuevo")
    void reenviarSinHistorial() {
        when(repository.findFirstByUsuarioIdOrderByFechaCreacionDesc(5L)).thenReturn(Optional.empty());

        service.reenviar(usuario);

        verify(correoService).enviarCodigo(eq("ana@empresa.com"), anyString(), eq(3L));
    }

    @Test
    @DisplayName("validar con código correcto lo marca como utilizado de inmediato")
    void validarCorrecto() {
        CodigoOtp vigente = otp("123456", 0, INICIO);
        otpPendiente(vigente);

        assertDoesNotThrow(() -> service.validar(5L, "123456"));

        assertTrue(vigente.isUtilizado());
        verify(repository).save(vigente);
    }

    @Test
    @DisplayName("validar sin código pendiente (reuso/anti-replay) responde CODIGO_INVALIDO")
    void validarSinPendiente() {
        when(repository.findFirstByUsuarioIdAndUtilizadoFalseOrderByFechaCreacionDesc(5L))
                .thenReturn(Optional.empty());

        OtpInvalidoException ex = assertThrows(OtpInvalidoException.class, () -> service.validar(5L, "123456"));

        assertEquals("CODIGO_INVALIDO", ex.getCodigo());
        assertEquals(400, ex.getEstado().value());
    }

    @Test
    @DisplayName("validar con código erróneo incrementa los intentos")
    void validarIncorrectoIncrementaIntentos() {
        CodigoOtp vigente = otp("123456", 0, INICIO);
        otpPendiente(vigente);

        OtpInvalidoException ex = assertThrows(OtpInvalidoException.class, () -> service.validar(5L, "000000"));

        assertEquals("CODIGO_INVALIDO", ex.getCodigo());
        assertEquals(1, vigente.getIntentosFallidos());
        assertFalse(vigente.isUtilizado());
        verify(repository).save(vigente);
    }

    @Test
    @DisplayName("El tercer intento fallido bloquea el código con 429 INTENTOS_AGOTADOS")
    void tercerIntentoBloquea() {
        CodigoOtp vigente = otp("123456", 2, INICIO);
        otpPendiente(vigente);

        OtpInvalidoException ex = assertThrows(OtpInvalidoException.class, () -> service.validar(5L, "000000"));

        assertEquals("INTENTOS_AGOTADOS", ex.getCodigo());
        assertEquals(429, ex.getEstado().value());
        assertEquals(3, vigente.getIntentosFallidos());
    }

    @Test
    @DisplayName("Un código bloqueado rechaza incluso el valor correcto")
    void codigoBloqueadoRechazaElCorrecto() {
        CodigoOtp bloqueado = otp("123456", 3, INICIO);
        otpPendiente(bloqueado);

        OtpInvalidoException ex = assertThrows(OtpInvalidoException.class, () -> service.validar(5L, "123456"));

        assertEquals("INTENTOS_AGOTADOS", ex.getCodigo());
        assertFalse(bloqueado.isUtilizado());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Un código expirado (más de 3 minutos) responde 400 CODIGO_EXPIRADO")
    void codigoExpirado() {
        CodigoOtp vigente = otp("123456", 0, INICIO);
        otpPendiente(vigente);
        clock.avanzar(Duration.ofMinutes(3));

        OtpInvalidoException ex = assertThrows(OtpInvalidoException.class, () -> service.validar(5L, "123456"));

        assertEquals("CODIGO_EXPIRADO", ex.getCodigo());
        assertEquals(400, ex.getEstado().value());
        assertFalse(vigente.isUtilizado());
    }
}
