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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Slf4j
@Component
public class DemoUserInitializer implements CommandLineRunner {

    private static final String CORREO_DEFAULT = "demo@ecommerce.com";
    private static final String PASSWORD_TEXTO = "Password123!";
    private static final String PIN_TEXTO = "1234";

    @Value("${demo.user.email:demo@ecommerce.com}")
    private String correoConfigurado;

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
    public void run(String... args) {
        inicializarUsuario(CORREO_DEFAULT, "PERJ800101HDFRNN01", "PERJ8001011A0", "9080123456789012");

        if (correoConfigurado != null && !correoConfigurado.isBlank()
                && !correoConfigurado.equalsIgnoreCase(CORREO_DEFAULT)) {
            String correoLimpio = correoConfigurado.trim().toLowerCase();
            String suffix = String.format("%04d", Math.abs(correoLimpio.hashCode() % 10000));
            String curp = "USER800101HDFR" + suffix;
            String rfc = "USER800101" + suffix.substring(0, 3);
            String numCuenta = "9080" + suffix + "12345678".substring(0, 8);

            inicializarUsuario(correoLimpio, curp, rfc, numCuenta);
        }
    }

    private void inicializarUsuario(String correo, String curpDefecto, String rfcDefecto, String numCuenta) {
        try {
            Cliente cliente = clienteRepository.findByCorreo(correo).orElse(null);

            if (cliente == null) {
                String curp = curpDefecto;
                String rfc = rfcDefecto;
                int counter = 0;
                while (clienteRepository.existsByCurp(curp) || clienteRepository.existsByRfc(rfc)) {
                    counter++;
                    String suf = String.format("%04d", (Math.abs(correo.hashCode() % 10000) + counter) % 10000);
                    curp = "USER800101HDFR" + suf;
                    rfc = "USER800101" + suf.substring(0, 3);
                }

                cliente = clienteRepository.save(Cliente.builder()
                        .curp(curp)
                        .rfc(rfc)
                        .correo(correo)
                        .nombre("Usuario")
                        .apellidoPaterno("Prueba")
                        .apellidoMaterno("Ecommerce")
                        .telefonoMovil("5512345678")
                        .fechaNacimiento(LocalDate.of(1990, 1, 1))
                        .estadoCivil(EstadoCivil.SOLTERO)
                        .sexo("M")
                        .nacionalidad("MEX")
                        .ingresoMensual(new BigDecimal("25000.00"))
                        .ocupacion("Desarrollador")
                        .empresa("Ecommerce S.A.")
                        .activo(true)
                        .build());
            }

            if (!cuentaRepository.existsByNumeroCuenta(numCuenta)) {
                cuentaRepository.save(Cuenta.builder()
                        .cliente(cliente)
                        .numeroCuenta(numCuenta)
                        .saldo(new BigDecimal("5000.00"))
                        .estatus(EstatusCuenta.ACTIVA)
                        .activa(true)
                        .build());
            }

            Usuario usuario = usuarioRepository.findByCorreo(correo).orElse(null);
            if (usuario == null) {
                usuario = Usuario.builder()
                        .cliente(cliente)
                        .correo(correo)
                        .passwordHash(passwordEncoder.encode(PASSWORD_TEXTO))
                        .pinHash(passwordEncoder.encode(PIN_TEXTO))
                        .rol("ROLE_CLIENTE")
                        .activo(true)
                        .build();
                usuarioRepository.save(usuario);
                log.info(">>> USUARIO CREADO EXITOSAMENTE: {} con password '{}' <<<", correo, PASSWORD_TEXTO);
            } else {
                usuario.setPasswordHash(passwordEncoder.encode(PASSWORD_TEXTO));
                usuario.setPinHash(passwordEncoder.encode(PIN_TEXTO));
                usuario.setActivo(true);
                usuarioRepository.save(usuario);
                log.info(">>> USUARIO ACTUALIZADO: password sincronizado a '{}' para {} <<<", PASSWORD_TEXTO, correo);
            }
        } catch (Exception e) {
            log.error("Error al inicializar usuario {}: {}", correo, e.getMessage(), e);
        }
    }
}
