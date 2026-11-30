package com.proyecto.servicios.integration;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.proyecto.servicios.config.security.AuthenticatedUser;
import com.proyecto.servicios.config.security.JwtAuthenticationFilter;
import com.proyecto.servicios.config.security.JwtTokenProvider;
import com.proyecto.servicios.config.security.UserDetailsServiceImpl;
import com.proyecto.servicios.controller.AuthController;
import com.proyecto.servicios.controller.CatProductoController;
import com.proyecto.servicios.controller.HistorialController;
import com.proyecto.servicios.controller.PagoServicioController;
import com.proyecto.servicios.entity.mongo.CatProductoDocument;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.CodigoOtp;
import com.proyecto.servicios.entity.sf.SesionActiva;
import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.exception.GlobalExceptionHandler;
import com.proyecto.servicios.model.PagoServicioRequest;
import com.proyecto.servicios.model.PagoServicioResponse;
import com.proyecto.servicios.model.gestopago.CatProductoResponse;
import com.proyecto.servicios.repositorys.mongo.CatProductoMongoRepository;
import com.proyecto.servicios.repositorys.sf.CodigoOtpRepository;
import com.proyecto.servicios.repositorys.sf.SesionActivaRepository;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import com.proyecto.servicios.repositorys.sf.UsuarioRepository;
import com.proyecto.servicios.service.CatProductoService;
import com.proyecto.servicios.service.Impl.AuthServiceImpl;
import com.proyecto.servicios.service.Impl.DosFactoresServiceImpl;
import com.proyecto.servicios.service.Impl.HistorialServiceImpl;
import com.proyecto.servicios.service.Impl.SesionServiceImpl;
import com.proyecto.servicios.service.OtpCorreoService;
import com.proyecto.servicios.service.PagoServicioService;
import com.proyecto.servicios.service.PinService;
import com.proyecto.servicios.util.OtpHasher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Flujo completo de punta a punta con los componentes reales de la aplicación
 * (controladores, filtro JWT, servicios de sesión/2FA/historial) y repositorios en memoria:
 * Login -> 2FA -> Catálogo -> Pago -> Historial, más sesión única y revocación.
 */
class IntegracionE2ETest {

    private static final String PASSWORD = "Secreta123!";
    private static final String CORREO = "ana@ecommerce.com";

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private final List<Usuario> usuarios = new ArrayList<>();
    private final List<SesionActiva> sesiones = new ArrayList<>();
    private final List<CodigoOtp> codigos = new ArrayList<>();
    private final AtomicReference<String> ultimoCodigo = new AtomicReference<>();

    private MockMvc mockMvc;
    private PagoServicioService pagoService;
    private TransaccionRepository transaccionRepository;
    private ListAppender<ILoggingEvent> logs;
    private Logger rootLogger;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        PasswordEncoder encoder = new BCryptPasswordEncoder(4);
        usuarios.add(crearUsuario(1L, 10L, CORREO, encoder));
        usuarios.add(crearUsuario(2L, 20L, "otro@ecommerce.com", encoder));

        UsuarioRepository usuarioRepository = usuarioRepositoryEnMemoria();
        SesionActivaRepository sesionRepository = sesionRepositoryEnMemoria();
        CodigoOtpRepository codigoRepository = codigoRepositoryEnMemoria();

        OtpCorreoService correo = mock(OtpCorreoService.class);
        doAnswer(inv -> {
            ultimoCodigo.set(inv.getArgument(1));
            return null;
        }).when(correo).enviarCodigo(anyString(), anyString(), anyLong());

        JwtTokenProvider tokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(tokenProvider, "jwtSecret",
                "5367566B59703373367639792F423F4528482B4D6251655468576D5A71347437");
        ReflectionTestUtils.setField(tokenProvider, "jwtExpirationMs", 3_600_000L);
        ReflectionTestUtils.setField(tokenProvider, "preAuthExpirationMs", 300_000L);
        tokenProvider.init();

        Clock reloj = Clock.systemUTC();
        SesionServiceImpl sesionService = new SesionServiceImpl(sesionRepository, reloj, 3_600_000L);
        DosFactoresServiceImpl dosFactores = new DosFactoresServiceImpl(
                codigoRepository, correo, new OtpHasher("secreto-e2e-para-otp-0123456789"), reloj);
        AuthServiceImpl authService = new AuthServiceImpl(
                usuarioRepository, encoder, tokenProvider, sesionService, dosFactores);

        CatProductoService catalogo = mock(CatProductoService.class);
        when(catalogo.obtenerCatalogo()).thenReturn(CatProductoResponse.exito(List.of(
                CatProductoDocument.builder().idProducto(101).producto("Recarga Telcel $100")
                        .idServicio(1).servicio("Telefonía").precio("100.00").activo(true).build())));

        pagoService = mock(PagoServicioService.class);
        when(pagoService.pagar(any(), any())).thenReturn(PagoServicioResponse.builder()
                .idTransaccion(UUID.randomUUID()).idDocumento("DOC-E2E-0001").upc("U1")
                .numeroCuenta("****9012").idProducto(101).idServicio(1).referencia("****5678")
                .monto(new BigDecimal("100.00")).estado(EstadoTransaccion.EXITOSA)
                .mensaje("Operación realizada con éxito").numAutorizacion("AUT-1")
                .fecha(OffsetDateTime.now()).build());

        transaccionRepository = mock(TransaccionRepository.class);
        when(transaccionRepository.findByCuentaClienteUsuarioIdAndEstadoOrderByFechaEnvioDesc(
                anyLong(), any(EstadoTransaccion.class), any(Pageable.class))).thenAnswer(inv -> {
            Long usuarioId = inv.getArgument(0);
            List<Transaccion> propias = usuarioId == 1L ? List.of(transaccionExitosa()) : List.of();
            return new PageImpl<>(propias, PageRequest.of(0, 10), propias.size());
        });
        CatProductoMongoRepository mongo = mock(CatProductoMongoRepository.class);
        when(mongo.findByIdProducto(101)).thenReturn(Optional.of(
                CatProductoDocument.builder().idProducto(101).producto("Recarga Telcel $100").build()));

        UserDetailsServiceImpl userDetails = new UserDetailsServiceImpl(usuarioRepository);
        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(tokenProvider, userDetails, sesionService);

        mockMvc = MockMvcBuilders.standaloneSetup(
                        new AuthController(authService),
                        new CatProductoController(catalogo),
                        new PagoServicioController(pagoService, mock(PinService.class)),
                        new HistorialController(new HistorialServiceImpl(transaccionRepository, mongo)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                .addFilters(
                        (request, response, chain) -> {
                            try {
                                chain.doFilter(request, response);
                            } finally {
                                SecurityContextHolder.clearContext();
                            }
                        },
                        jwtFilter)
                .build();

        rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        logs = new ListAppender<>();
        logs.start();
        rootLogger.addAppender(logs);
    }

    @AfterEach
    void tearDown() {
        rootLogger.detachAppender(logs);
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Flujo completo: Login -> 2FA -> Catálogo -> Pago -> Historial")
    void flujoCompleto() throws Exception {
        String token = iniciarSesion(CORREO, "MOBILE");

        mockMvc.perform(get("/api/v1/productos/catalogo").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productos[0].idProducto").value(101));

        mockMvc.perform(post("/pagos-servicios").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new PagoServicioRequest(
                                "9080123456789012", 1, 101, "DOC-E2E-0001", "5512345678",
                                new BigDecimal("100.00"), "1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datos.estado").value("EXITOSA"));

        ArgumentCaptor<AuthenticatedUser> usuario = ArgumentCaptor.forClass(AuthenticatedUser.class);
        verify(pagoService).pagar(any(), usuario.capture());
        assertEquals(1L, usuario.getValue().usuarioId());
        assertEquals(10L, usuario.getValue().clienteId());

        mockMvc.perform(get("/api/v1/historial/compras").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datos.contenido.length()").value(1))
                .andExpect(jsonPath("$.datos.contenido[0].autorizacionProveedor").value("AUT-1"))
                .andExpect(jsonPath("$.datos.contenido[0].descripcionProducto").value("Recarga Telcel $100"));
        verify(transaccionRepository).findByCuentaClienteUsuarioIdAndEstadoOrderByFechaEnvioDesc(
                eq(1L), eq(EstadoTransaccion.EXITOSA), any(Pageable.class));
    }

    @Test
    @DisplayName("Sesión única: el login Web con sesión Móvil activa da 409; al forzar el cierre el token móvil queda revocado")
    void sesionUnicaYRevocacion() throws Exception {
        String tokenMovil = iniciarSesion(CORREO, "MOBILE");

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(CORREO, "WEB")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.plataforma").value("MOBILE"))
                .andExpect(jsonPath("$.token").doesNotExist());

        MvcResult forzado = mockMvc.perform(post("/auth/forzar-cierre-sesion")
                        .contentType(MediaType.APPLICATION_JSON).content(credenciales(CORREO, "WEB")))
                .andExpect(status().isOk())
                .andReturn();
        String tokenWeb = validarOtp(leer(forzado, "preAuthToken"));

        mockMvc.perform(get("/api/v1/productos/catalogo").header("Authorization", "Bearer " + tokenMovil))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("SESION_REVOCADA_O_EXPIRADA"));
        mockMvc.perform(get("/api/v1/productos/catalogo").header("Authorization", "Bearer " + tokenWeb))
                .andExpect(status().isOk());

        mockMvc.perform(post("/auth/logout").header("Authorization", "Bearer " + tokenWeb))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/productos/catalogo").header("Authorization", "Bearer " + tokenWeb))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Aislamiento por usuario: otro usuario no ve las compras del primero")
    void historialAislado() throws Exception {
        String tokenOtro = iniciarSesion("otro@ecommerce.com", "WEB");

        mockMvc.perform(get("/api/v1/historial/compras").param("usuarioId", "1")
                        .header("Authorization", "Bearer " + tokenOtro))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datos.contenido.length()").value(0));
        verify(transaccionRepository).findByCuentaClienteUsuarioIdAndEstadoOrderByFechaEnvioDesc(
                eq(2L), eq(EstadoTransaccion.EXITOSA), any(Pageable.class));
    }

    @Test
    @DisplayName("OTP: código erróneo da 400, el tercer intento 429 y un código usado no puede reutilizarse")
    void otpIntentosYReuso() throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credenciales(CORREO, "WEB"))).andExpect(status().isOk()).andReturn();
        String preAuth = leer(login, "preAuthToken");
        String correcto = ultimoCodigo.get();
        String incorrecto = "000000".equals(correcto) ? "111111" : "000000";

        validarConCodigo(preAuth, incorrecto, 400);
        validarConCodigo(preAuth, incorrecto, 400);
        validarConCodigo(preAuth, incorrecto, 429);
        validarConCodigo(preAuth, correcto, 429);

        MvcResult segundo = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credenciales(CORREO, "WEB"))).andExpect(status().isOk()).andReturn();
        String preAuth2 = leer(segundo, "preAuthToken");
        String nuevo = ultimoCodigo.get();
        validarConCodigo(preAuth2, nuevo, 200);
        validarConCodigo(preAuth2, nuevo, 400);
    }

    @Test
    @DisplayName("Credenciales inválidas y preAuthToken inválido responden 401 sin emitir tokens")
    void credencialesInvalidas() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + CORREO + "\",\"password\":\"incorrecta\",\"plataforma\":\"WEB\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/auth/2fa/validar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preAuthToken\":\"no.es.jwt\",\"codigo\":\"123456\"}"))
                .andExpect(status().isUnauthorized());
        assertNull(ultimoCodigo.get());
    }

    @Test
    @DisplayName("Ningún log contiene contraseñas, códigos OTP ni tokens JWT")
    void sinDatosSensiblesEnLogs() throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(credenciales(CORREO, "MOBILE"))).andExpect(status().isOk()).andReturn();
        String preAuth = leer(login, "preAuthToken");
        String codigo = ultimoCodigo.get();
        String token = validarConCodigo(preAuth, codigo, 200);
        mockMvc.perform(get("/api/v1/productos/catalogo").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isOk());

        for (ILoggingEvent evento : logs.list) {
            String mensaje = evento.getFormattedMessage();
            assertFalse(mensaje.contains(PASSWORD), mensaje);
            assertFalse(mensaje.contains(codigo), mensaje);
            assertFalse(mensaje.contains(token), mensaje);
            assertFalse(mensaje.contains(preAuth), mensaje);
        }
    }

    // ---------------------------------------------------------------- utilidades

    private String iniciarSesion(String correo, String plataforma) throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(correo, plataforma)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andReturn();
        return validarOtp(leer(login, "preAuthToken"));
    }

    private String validarOtp(String preAuthToken) throws Exception {
        assertNotNull(ultimoCodigo.get(), "debe haberse enviado un OTP por correo");
        return validarConCodigo(preAuthToken, ultimoCodigo.get(), 200);
    }

    private String validarConCodigo(String preAuthToken, String codigo, int estadoEsperado) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/auth/2fa/validar")
                        .contentType(MediaType.APPLICATION_JSON).header("User-Agent", "JUnit-E2E")
                        .content("{\"preAuthToken\":\"" + preAuthToken + "\",\"codigo\":\"" + codigo + "\"}"))
                .andExpect(status().is(estadoEsperado))
                .andReturn();
        return estadoEsperado == 200 ? leer(resultado, "token") : null;
    }

    private String credenciales(String correo, String plataforma) {
        return "{\"correo\":\"" + correo + "\",\"password\":\"" + PASSWORD + "\",\"plataforma\":\"" + plataforma + "\"}";
    }

    private String leer(MvcResult resultado, String campo) throws Exception {
        JsonNode json = mapper.readTree(resultado.getResponse().getContentAsString());
        return json.get(campo).asText();
    }

    private Usuario crearUsuario(Long id, Long clienteId, String correo, PasswordEncoder encoder) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setCorreo(correo);
        usuario.setPasswordHash(encoder.encode(PASSWORD));
        usuario.setRol("ROLE_CLIENTE");
        usuario.setActivo(true);
        usuario.setCliente(Cliente.builder().id(clienteId).activo(true).build());
        return usuario;
    }

    private Transaccion transaccionExitosa() {
        return Transaccion.builder().id(UUID.randomUUID()).idProducto(101).idServicio(1)
                .referenciaEnmascarada("****5678").monto(new BigDecimal("100.00"))
                .estado(EstadoTransaccion.EXITOSA).autorizacionProveedor("AUT-1")
                .fechaEnvio(OffsetDateTime.now()).build();
    }

    private UsuarioRepository usuarioRepositoryEnMemoria() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        when(repo.findByCorreo(anyString())).thenAnswer(inv -> usuarios.stream()
                .filter(u -> u.getCorreo().equals(inv.getArgument(0))).findFirst());
        return repo;
    }

    private SesionActivaRepository sesionRepositoryEnMemoria() {
        SesionActivaRepository repo = mock(SesionActivaRepository.class);
        when(repo.findByUsuarioIdAndActivaTrue(anyLong())).thenAnswer(inv -> sesiones.stream()
                .filter(s -> s.getUsuarioId().equals(inv.getArgument(0)) && s.isActiva()).findFirst());
        when(repo.findByTokenHashAndActivaTrue(anyString())).thenAnswer(inv -> sesiones.stream()
                .filter(s -> s.getTokenHash().equals(inv.getArgument(0)) && s.isActiva()).findFirst());
        doAnswer(inv -> {
            sesiones.stream().filter(s -> s.getUsuarioId().equals(inv.getArgument(0)))
                    .forEach(s -> s.setActiva(false));
            return null;
        }).when(repo).deshabilitarSesionesPrevias(anyLong());
        when(repo.saveAndFlush(any(SesionActiva.class))).thenAnswer(inv -> guardarSesion(inv.getArgument(0)));
        when(repo.save(any(SesionActiva.class))).thenAnswer(inv -> guardarSesion(inv.getArgument(0)));
        return repo;
    }

    private SesionActiva guardarSesion(SesionActiva sesion) {
        if (!sesiones.contains(sesion)) {
            sesiones.add(sesion);
        }
        return sesion;
    }

    private CodigoOtpRepository codigoRepositoryEnMemoria() {
        CodigoOtpRepository repo = mock(CodigoOtpRepository.class);
        when(repo.findFirstByUsuarioIdAndUtilizadoFalseOrderByFechaCreacionDesc(anyLong())).thenAnswer(inv ->
                codigos.stream().filter(c -> c.getUsuarioId().equals(inv.getArgument(0)) && !c.isUtilizado())
                        .reduce((a, b) -> b.getFechaCreacion().isBefore(a.getFechaCreacion()) ? a : b));
        when(repo.findFirstByUsuarioIdOrderByFechaCreacionDesc(anyLong())).thenAnswer(inv ->
                codigos.stream().filter(c -> c.getUsuarioId().equals(inv.getArgument(0)))
                        .reduce((a, b) -> b.getFechaCreacion().isBefore(a.getFechaCreacion()) ? a : b));
        when(repo.invalidarPendientes(anyLong())).thenAnswer(inv -> {
            List<CodigoOtp> pendientes = codigos.stream()
                    .filter(c -> c.getUsuarioId().equals(inv.getArgument(0)) && !c.isUtilizado()).toList();
            pendientes.forEach(c -> c.setUtilizado(true));
            return pendientes.size();
        });
        when(repo.save(any(CodigoOtp.class))).thenAnswer(inv -> {
            CodigoOtp codigo = inv.getArgument(0);
            if (!codigos.contains(codigo)) {
                codigos.add(codigo);
            }
            return codigo;
        });
        return repo;
    }
}
