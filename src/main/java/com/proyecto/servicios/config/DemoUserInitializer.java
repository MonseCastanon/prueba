package com.proyecto.servicios.config;

import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Cuenta;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.enums.EstadoCivil;
import com.proyecto.servicios.enums.EstatusCuenta;
import com.proyecto.servicios.repositorys.sf.ClienteRepository;
import com.proyecto.servicios.repositorys.sf.CuentaRepository;
import com.proyecto.servicios.repositorys.sf.UsuarioRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Slf4j
@Component
public class DemoUserInitializer implements CommandLineRunner {

    private static final String CORREO = "demo@ecommerce.com";
    private static final String PASSWORD_TEXTO = "Password123!";
    private static final String PIN_TEXTO = "1234";

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final CuentaRepository cuentaRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoUserInitializer(UsuarioRepository usuarioRepository,
                               ClienteRepository clienteRepository,
                               CuentaRepository cuentaRepository,
                               PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.cuentaRepository = cuentaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional("sfTransactionManager")
    public void run(String... args) {
        try {
            Cliente cliente = clienteRepository.findByCorreo(CORREO)
                    .orElseGet(() -> clienteRepository.save(Cliente.builder()
                            .curp("PERJ800101HDFRNN01")
                            .rfc("PERJ8001011A0")
                            .correo(CORREO)
                            .nombre("Juan")
                            .apellidoPaterno("Perez")
                            .apellidoMaterno("Lopez")
                            .telefonoMovil("5512345678")
                            .fechaNacimiento(LocalDate.of(1980, 1, 1))
                            .estadoCivil(EstadoCivil.SOLTERO)
                            .sexo("M")
                            .nacionalidad("MEX")
                            .ingresoMensual(new BigDecimal("25000.00"))
                            .ocupacion("Desarrollador")
                            .empresa("Ecommerce S.A.")
                            .activo(true)
                            .build()));

            String numCuenta = "9080123456789012";
            if (!cuentaRepository.existsByNumeroCuenta(numCuenta)) {
                cuentaRepository.save(Cuenta.builder()
                        .cliente(cliente)
                        .numeroCuenta(numCuenta)
                        .saldo(new BigDecimal("5000.00"))
                        .estatus(EstatusCuenta.ACTIVA)
                        .activa(true)
                        .build());
            }

            Usuario usuario = usuarioRepository.findByCorreo(CORREO).orElse(null);
            if (usuario == null) {
                usuario = Usuario.builder()
                        .cliente(cliente)
                        .correo(CORREO)
                        .passwordHash(passwordEncoder.encode(PASSWORD_TEXTO))
                        .pinHash(passwordEncoder.encode(PIN_TEXTO))
                        .rol("ROLE_CLIENTE")
                        .activo(true)
                        .build();
                usuarioRepository.save(usuario);
                log.info(">>> USUARIO DEMO CREADO EXITOSAMENTE: {} con password '{}' <<<", CORREO, PASSWORD_TEXTO);
            } else {
                usuario.setPasswordHash(passwordEncoder.encode(PASSWORD_TEXTO));
                usuario.setPinHash(passwordEncoder.encode(PIN_TEXTO));
                usuario.setActivo(true);
                usuarioRepository.save(usuario);
                log.info(">>> USUARIO DEMO ACTUALIZADO: password sincronizado a '{}' <<<", PASSWORD_TEXTO);
            }
        } catch (Exception e) {
            log.error("Error al inicializar usuario demo: {}", e.getMessage(), e);
        }
    }
}
