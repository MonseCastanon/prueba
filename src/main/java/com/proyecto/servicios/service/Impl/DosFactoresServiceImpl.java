package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.sf.CodigoOtp;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.exception.OtpInvalidoException;
import com.proyecto.servicios.exception.OtpInvalidoException.Motivo;
import com.proyecto.servicios.exception.TooManyRequestsException;
import com.proyecto.servicios.repositorys.sf.CodigoOtpRepository;
import com.proyecto.servicios.service.DosFactoresService;
import com.proyecto.servicios.service.OtpCorreoService;
import com.proyecto.servicios.util.OtpHasher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
public class DosFactoresServiceImpl implements DosFactoresService {

    static final Duration VIGENCIA = Duration.ofMinutes(3);
    static final Duration BLOQUEO_REENVIO = Duration.ofSeconds(60);
    static final int MAX_INTENTOS = 3;
    private static final int LIMITE_CODIGO = 1_000_000;

    private final CodigoOtpRepository codigoRepository;
    private final OtpCorreoService correoService;
    private final OtpHasher hasher;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public DosFactoresServiceImpl(CodigoOtpRepository codigoRepository,
                                  OtpCorreoService correoService,
                                  OtpHasher hasher,
                                  Clock clock) {
        this.codigoRepository = codigoRepository;
        this.correoService = correoService;
        this.hasher = hasher;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void generarYEnviar(Usuario usuario) {
        codigoRepository.invalidarPendientes(usuario.getId());

        String codigo = String.format("%06d", random.nextInt(LIMITE_CODIGO));
        Instant ahora = clock.instant();
        codigoRepository.save(CodigoOtp.builder()
                .id(UUID.randomUUID())
                .usuarioId(usuario.getId())
                .codigoHash(hasher.hash(codigo))
                .intentosFallidos(0)
                .utilizado(false)
                .fechaCreacion(ahora)
                .fechaExpiracion(ahora.plus(VIGENCIA))
                .build());

        correoService.enviarCodigo(usuario.getCorreo(), codigo, VIGENCIA.toMinutes());
        log.info("Código OTP emitido para el usuario id={}", usuario.getId());
    }

    @Override
    @Transactional
    public void reenviar(Usuario usuario) {
        Instant ahora = clock.instant();
        codigoRepository.findFirstByUsuarioIdOrderByFechaCreacionDesc(usuario.getId())
                .filter(ultimo -> ultimo.getFechaCreacion().plus(BLOQUEO_REENVIO).isAfter(ahora))
                .ifPresent(ultimo -> {
                    throw new TooManyRequestsException(
                            "Debe esperar " + BLOQUEO_REENVIO.toSeconds() + " segundos para solicitar un nuevo código");
                });
        generarYEnviar(usuario);
    }

    @Override
    @Transactional(noRollbackFor = OtpInvalidoException.class)
    public void validar(Long usuarioId, String codigo) {
        CodigoOtp otp = codigoRepository
                .findFirstByUsuarioIdAndUtilizadoFalseOrderByFechaCreacionDesc(usuarioId)
                .orElseThrow(() -> new OtpInvalidoException(Motivo.CODIGO_INVALIDO));

        if (otp.getIntentosFallidos() >= MAX_INTENTOS) {
            throw new OtpInvalidoException(Motivo.INTENTOS_AGOTADOS);
        }
        if (!otp.getFechaExpiracion().isAfter(clock.instant())) {
            throw new OtpInvalidoException(Motivo.CODIGO_EXPIRADO);
        }
        if (!hasher.coincide(codigo, otp.getCodigoHash())) {
            rechazarCodigoIncorrecto(otp);
        }

        otp.setUtilizado(true);
        codigoRepository.save(otp);
    }

    private void rechazarCodigoIncorrecto(CodigoOtp otp) {
        otp.setIntentosFallidos(otp.getIntentosFallidos() + 1);
        codigoRepository.save(otp);
        boolean agotado = otp.getIntentosFallidos() >= MAX_INTENTOS;
        throw new OtpInvalidoException(agotado ? Motivo.INTENTOS_AGOTADOS : Motivo.CODIGO_INVALIDO);
    }
}
