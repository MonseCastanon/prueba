package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Cuenta;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.enums.EstatusCuenta;
import com.proyecto.servicios.exception.BusinessRuleException;
import com.proyecto.servicios.exception.DuplicateResourceException;
import com.proyecto.servicios.exception.ResourceNotFoundException;
import com.proyecto.servicios.model.ClienteActualizaRequest;
import com.proyecto.servicios.model.ClienteRegistroRequest;
import com.proyecto.servicios.model.ClienteResponse;
import com.proyecto.servicios.model.DomicilioRequest;
import com.proyecto.servicios.repositorys.sf.ClienteRepository;
import com.proyecto.servicios.repositorys.sf.CuentaRepository;
import com.proyecto.servicios.service.Impl.ClienteServiceImpl;
import com.proyecto.servicios.util.GeneradorCuentaUtil;
import org.springframework.data.jpa.domain.Specification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClienteServiceImplTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private GeneradorCuentaUtil generadorCuentaUtil;

    @InjectMocks
    private ClienteServiceImpl clienteService;

    private ClienteRegistroRequest registroRequest;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(clienteService, "saldoInicialDefault", new BigDecimal("1500.00"));
        ReflectionTestUtils.setField(clienteService, "prefijoCuenta", "9080");
        ReflectionTestUtils.setField(clienteService, "edadMinima", 18);

        DomicilioRequest dom = DomicilioRequest.builder()
                .calle("Insurgentes Sur")
                .numeroExterior("123")
                .colonia("JuÃ¡rez")
                .municipio("CuauhtÃ©moc")
                .estado("CDMX")
                .codigoPostal("06600")
                .pais("MEX")
                .build();

        registroRequest = ClienteRegistroRequest.builder()
                .nombre("Juan")
                .apellidoPaterno("PÃ©rez")
                .apellidoMaterno("LÃ³pez")
                .fechaNacimiento(LocalDate.of(1995, 5, 20))
                .curp("pelj950520hdfxxx01") // minÃºsculas
                .rfc("pelj950520xx1") // minÃºsculas
                .correo("JUAN.PEREZ@EMPRESA.COM") // mayÃºsculas
                .password("Password123!")
                .pin("1234")
                .domicilio(dom)
                .build();
    }

    @Test
    @DisplayName("Registrar cliente normaliza CURP/RFC a mayÃºsculas y correo a minÃºsculas para validaciÃ³n de unicidad")
    void testRegistrarClienteNormalizacionUnicidad() {
        when(clienteRepository.existsByCurp("PELJ950520HDFXXX01")).thenReturn(false);
        when(clienteRepository.existsByRfc("PELJ950520XX1")).thenReturn(false);
        when(clienteRepository.existsByCorreo("juan.perez@empresa.com")).thenReturn(false);

        when(generadorCuentaUtil.generarNumeroCuenta(anyString())).thenReturn("9080123456");
        when(cuentaRepository.existsByNumeroCuenta("9080123456")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashedValue");

        when(clienteRepository.save(any(Cliente.class))).thenAnswer(invocation -> {
            Cliente c = invocation.getArgument(0);
            c.setId(10L);
            return c;
        });

        ClienteResponse resp = clienteService.registrarCliente(registroRequest);

        assertNotNull(resp);
        assertEquals("PELJ950520HDFXXX01", resp.getCurp());
        assertEquals("PELJ950520XX1", resp.getRfc());
        assertEquals("juan.perez@empresa.com", resp.getCorreo());

        verify(clienteRepository).existsByCurp("PELJ950520HDFXXX01");
        verify(clienteRepository).existsByRfc("PELJ950520XX1");
        verify(clienteRepository).existsByCorreo("juan.perez@empresa.com");
    }

    @Test
    @DisplayName("Rechaza registro si la CURP ya existe (ignorando mayÃºsculas/minÃºsculas)")
    void testRegistrarClienteCurpDuplicada() {
        when(clienteRepository.existsByCurp("PELJ950520HDFXXX01")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> clienteService.registrarCliente(registroRequest));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza registro si solicitante es menor de edad")
    void testRegistrarClienteMenorDeEdad() {
        registroRequest.setFechaNacimiento(LocalDate.now().minusYears(17));

        assertThrows(BusinessRuleException.class, () -> clienteService.registrarCliente(registroRequest));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Actualizar cliente normaliza correo y valida unicidad")
    void testActualizarClienteNormalizaCorreo() {
        Cliente clienteExistente = Cliente.builder()
                .id(1L)
                .nombre("Juan")
                .apellidoPaterno("PÃ©rez")
                .correo("antiguo@empresa.com")
                .activo(true)
                .cuentas(new ArrayList<>())
                .build();

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(clienteExistente));
        when(clienteRepository.existsByCorreo("nuevo@empresa.com")).thenReturn(false);
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteActualizaRequest actReq = ClienteActualizaRequest.builder()
                .id(1L)
                .nombre("Juan")
                .apellidoPaterno("PÃ©rez")
                .correo("NUEVO@EMPRESA.COM")
                .fechaNacimiento(LocalDate.of(1995, 5, 20))
                .build();

        ClienteResponse resp = clienteService.actualizarCliente(1L, actReq);

        assertNotNull(resp);
        assertEquals("nuevo@empresa.com", resp.getCorreo());
        verify(clienteRepository).existsByCorreo("nuevo@empresa.com");
    }

    @Test
    @DisplayName("Consultar por CURP lanza ResourceNotFoundException si no existe")
    void testConsultarPorCurpNoExiste() {
        when(clienteRepository.findByCurp("NOEXISTE1234567890")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorCurp("noexiste1234567890"));
    }

    @Test
    @DisplayName("Registrar cliente con foto de rostro y huella en Base64 exitoso")
    void testRegistrarClienteBiometriaValida() {
        registroRequest.setFotoRostroBase64("VGVzdEZvdG8=");
        registroRequest.setTemplateDactilarBase64("VGVzdEh1ZWxsYQ==");

        when(clienteRepository.existsByCurp(anyString())).thenReturn(false);
        when(clienteRepository.existsByRfc(anyString())).thenReturn(false);
        when(clienteRepository.existsByCorreo(anyString())).thenReturn(false);
        when(generadorCuentaUtil.generarNumeroCuenta(anyString())).thenReturn("9080123456");
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteResponse resp = clienteService.registrarCliente(registroRequest);
        assertNotNull(resp);
    }

    @Test
    @DisplayName("Registrar cliente con Base64 biomÃ©trico invÃ¡lido lanza BusinessRuleException")
    void testRegistrarClienteBiometriaInvalida() {
        registroRequest.setFotoRostroBase64("!!!NO_BASE64!!!");
        when(clienteRepository.existsByCurp(anyString())).thenReturn(false);
        when(clienteRepository.existsByRfc(anyString())).thenReturn(false);
        when(clienteRepository.existsByCorreo(anyString())).thenReturn(false);

        assertThrows(BusinessRuleException.class, () -> clienteService.registrarCliente(registroRequest));
    }

    @Test
    @DisplayName("Actualizar cliente falla si estÃ¡ inactivo")
    void testActualizarClienteInactivo() {
        Cliente inactivo = Cliente.builder().id(1L).activo(false).build();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(inactivo));

        ClienteActualizaRequest req = ClienteActualizaRequest.builder().nombre("Otro").build();
        assertThrows(BusinessRuleException.class, () -> clienteService.actualizarCliente(1L, req));
    }

    @Test
    @DisplayName("Actualizar cliente falla si el nuevo correo ya pertenece a otro cliente")
    void testActualizarClienteCorreoDuplicado() {
        Cliente existente = Cliente.builder().id(1L).correo("orig@empresa.com").activo(true).build();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(clienteRepository.existsByCorreo("duplicado@empresa.com")).thenReturn(true);

        ClienteActualizaRequest req = ClienteActualizaRequest.builder().correo("duplicado@empresa.com").build();
        assertThrows(DuplicateResourceException.class, () -> clienteService.actualizarCliente(1L, req));
    }

    @Test
    @DisplayName("Patch cliente exitoso actualizando datos permitidos")
    void testPatchClienteExitoso() {
        Cliente cliente = Cliente.builder()
                .id(1L)
                .nombre("Pedro")
                .activo(true)
                .correo("pedro@empresa.com")
                .cuentas(new ArrayList<>())
                .build();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        com.proyecto.servicios.model.ClientePatchRequest patchReq = new com.proyecto.servicios.model.ClientePatchRequest();
        patchReq.setNombre("Pedro Antonio");
        patchReq.setTelefonoMovil("5512345678");

        ClienteResponse resp = clienteService.patchCliente(1L, patchReq);
        assertNotNull(resp);
        assertEquals("Pedro Antonio", resp.getNombre());
    }

    @Test
    @DisplayName("Patch cliente falla si intenta modificar CURP o RFC")
    void testPatchClienteCurpProhibida() {
        Cliente cliente = Cliente.builder().id(1L).activo(true).build();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));

        com.proyecto.servicios.model.ClientePatchRequest patchReq = new com.proyecto.servicios.model.ClientePatchRequest();
        patchReq.setCurp("NUEVACURP12345678");

        assertThrows(BusinessRuleException.class, () -> clienteService.patchCliente(1L, patchReq));
    }

    @Test
    @DisplayName("Baja lÃ³gica desactiva cliente, usuario y cuentas asociadas")
    void testBajaLogicaClienteExitoso() {
        Cuenta cta = Cuenta.builder()
                .id(5L)
                .numeroCuenta("90801234")
                .estatus(EstatusCuenta.ACTIVA)
                .activa(true)
                .build();
        Usuario usr = new Usuario();
        usr.setActivo(true);

        Cliente cliente = Cliente.builder()
                .id(1L)
                .activo(true)
                .usuario(usr)
                .cuentas(new ArrayList<>(List.of(cta)))
                .build();

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));

        com.proyecto.servicios.model.GenericResponse resp = clienteService.bajaLogicaCliente(1L);

        assertEquals(0, resp.getCodigo());
        assertFalse(cliente.getActivo());
        assertFalse(usr.getActivo());
        assertEquals(EstatusCuenta.CANCELADA, cta.getEstatus());
        assertFalse(cta.getActiva());
        verify(clienteRepository).save(cliente);
    }

    @Test
    @DisplayName("Baja lÃ³gica falla si el cliente ya estÃ¡ inactivo")
    void testBajaLogicaClienteYaInactivo() {
        Cliente cliente = Cliente.builder().id(1L).activo(false).build();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));

        assertThrows(BusinessRuleException.class, () -> clienteService.bajaLogicaCliente(1L));
    }

    @Test
    @DisplayName("Consultar por RFC exitoso")
    void testConsultarPorRfcExitoso() {
        Cliente cliente = Cliente.builder().id(1L).rfc("PELJ950520XX1").cuentas(new ArrayList<>()).build();
        when(clienteRepository.findByRfc("PELJ950520XX1")).thenReturn(Optional.of(cliente));

        ClienteResponse resp = clienteService.consultarPorRfc("pelj950520xx1");
        assertNotNull(resp);
        assertEquals("PELJ950520XX1", resp.getRfc());
    }

    @Test
    @DisplayName("Consultar por nÃºmero de cuenta exitoso")
    void testConsultarPorNumeroCuentaExitoso() {
        Cliente cliente = Cliente.builder().id(1L).cuentas(new ArrayList<>()).build();
        when(clienteRepository.findByNumeroCuenta("9080123456")).thenReturn(Optional.of(cliente));

        ClienteResponse resp = clienteService.consultarPorNumeroCuenta("9080123456");
        assertNotNull(resp);
    }

    @Test
    @DisplayName("Consultar todos retorna lista de clientes")
    void testConsultarTodos() {
        Cliente c1 = Cliente.builder().id(1L).cuentas(new ArrayList<>()).build();
        when(clienteRepository.findAll()).thenReturn(List.of(c1));

        List<ClienteResponse> lista = clienteService.consultarTodos();
        assertEquals(1, lista.size());
    }

    @Test
    @DisplayName("Buscar por rango de fechas retorna clientes mapeados")
    void testBuscarPorRangoFechas() {
        Cliente c1 = Cliente.builder().id(1L).cuentas(new ArrayList<>()).build();
        when(clienteRepository.findClientesByRangoFechas(any(), any())).thenReturn(List.of(c1));

        List<ClienteResponse> lista = clienteService.buscarPorRangoFechas(
                java.time.OffsetDateTime.now().minusDays(7),
                java.time.OffsetDateTime.now());
        assertEquals(1, lista.size());
    }

    @Test
    @DisplayName("Consultar por ID exitoso y no encontrado")
    void testConsultarPorId() {
        Cliente cliente = Cliente.builder().id(10L).cuentas(null).build();
        when(clienteRepository.findById(10L)).thenReturn(Optional.of(cliente));

        ClienteResponse resp = clienteService.consultarPorId(10L);
        assertNotNull(resp);
        assertEquals(10L, resp.getId());

        when(clienteRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorId(999L));
    }

    @Test
    @DisplayName("Buscar por filtros delega en especificaciÃ³n de cliente")
    void testBuscarPorFiltros() {
        Cliente c = Cliente.builder().id(1L).nombre("Juan").cuentas(new ArrayList<>()).build();
        when(clienteRepository.findAll(org.mockito.ArgumentMatchers.<Specification<Cliente>>any())).thenReturn(List.of(c));

        List<ClienteResponse> resultado = clienteService.buscarPorFiltros("Juan", "Perez", "Lopez", "CURP123", true);
        assertNotNull(resultado);
        assertEquals(1, resultado.size());
    }

    @Test
    @DisplayName("Validaciones de parÃ¡metros vacÃ­os o no encontrados en consultas")
    void testConsultasParametrosVacios() {
        // CURP vacÃ­a o existente
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorCurp(null));
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorCurp("   "));

        Cliente cliente = Cliente.builder().id(1L).curp("CURP123456").cuentas(new ArrayList<>()).build();
        when(clienteRepository.findByCurp("CURP123456")).thenReturn(Optional.of(cliente));
        ClienteResponse respCurp = clienteService.consultarPorCurp("curp123456");
        assertNotNull(respCurp);

        // RFC vacÃ­o o no encontrado
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorRfc(null));
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorRfc("   "));
        when(clienteRepository.findByRfc("NO_EXISTE")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorRfc("NO_EXISTE"));

        // Cuenta vacÃ­a o no encontrada
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorNumeroCuenta(null));
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorNumeroCuenta("   "));
        when(clienteRepository.findByNumeroCuenta("NO_EXISTE")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> clienteService.consultarPorNumeroCuenta("NO_EXISTE"));
    }

    @Test
    @DisplayName("Registrar cliente detecta RFC duplicado y correo duplicado")
    void testRegistrarClienteRfcYCorreoDuplicados() {
        when(clienteRepository.existsByCurp(anyString())).thenReturn(false);
        when(clienteRepository.existsByRfc(anyString())).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> clienteService.registrarCliente(registroRequest));

        when(clienteRepository.existsByRfc(anyString())).thenReturn(false);
        when(clienteRepository.existsByCorreo(anyString())).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> clienteService.registrarCliente(registroRequest));
    }

    @Test
    @DisplayName("Registrar cliente sin PIN, sin domicilio y reintento de nÃºmero de cuenta Ãºnico")
    void testRegistrarClienteCasosOpcionales() {
        registroRequest.setPin(null);
        registroRequest.setDomicilio(null);
        registroRequest.setSexo("m");
        registroRequest.setNacionalidad("mexicana");

        when(clienteRepository.existsByCurp(anyString())).thenReturn(false);
        when(clienteRepository.existsByRfc(anyString())).thenReturn(false);
        when(clienteRepository.existsByCorreo(anyString())).thenReturn(false);

        // Forzar ciclo do-while en generarNumeroCuentaUnico
        when(generadorCuentaUtil.generarNumeroCuenta(anyString())).thenReturn("9080111111", "9080222222");
        when(cuentaRepository.existsByNumeroCuenta("9080111111")).thenReturn(true);
        when(cuentaRepository.existsByNumeroCuenta("9080222222")).thenReturn(false);

        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteResponse resp = clienteService.registrarCliente(registroRequest);
        assertNotNull(resp);
    }

    @Test
    @DisplayName("ValidaciÃ³n de fecha de nacimiento requerida y no futura")
    void testValidarMayoriaEdadCasos() {
        registroRequest.setFechaNacimiento(null);
        assertThrows(BusinessRuleException.class, () -> clienteService.registrarCliente(registroRequest));

        registroRequest.setFechaNacimiento(LocalDate.now().plusDays(1));
        assertThrows(BusinessRuleException.class, () -> clienteService.registrarCliente(registroRequest));
    }

    @Test
    @DisplayName("Actualizar cliente con domicilio nuevo y usuario asociado")
    void testActualizarClienteDomicilioNuevoYUsuario() {
        Cliente cliente = Cliente.builder()
                .id(1L)
                .nombre("Ana")
                .apellidoPaterno("Gomez")
                .correo("ana@correo.com")
                .activo(true)
                .domicilio(null)
                .usuario(Usuario.builder().correo("ana@correo.com").build())
                .cuentas(new ArrayList<>())
                .build();

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteActualizaRequest actReq = ClienteActualizaRequest.builder()
                .id(1L)
                .nombre("Ana Maria")
                .apellidoPaterno("Gomez")
                .correo(null) // no cambia correo
                .sexo("f")
                .nacionalidad("mexicana")
                .domicilio(DomicilioRequest.builder().calle("Reforma").numeroExterior("100").pais(null).build())
                .build();

        ClienteResponse resp = clienteService.actualizarCliente(1L, actReq);
        assertNotNull(resp);
        assertEquals("Ana Maria", resp.getNombre());
    }

    @Test
    @DisplayName("Patch cliente con todos los campos opcionales, domicilio y cambio de correo")
    void testPatchClienteTodosLosCampos() {
        Cliente cliente = Cliente.builder()
                .id(1L)
                .nombre("Carlos")
                .activo(true)
                .correo("carlos@mail.com")
                .usuario(Usuario.builder().correo("carlos@mail.com").build())
                .cuentas(new ArrayList<>())
                .build();

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.existsByCorreo("nuevo_carlos@mail.com")).thenReturn(false);
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        com.proyecto.servicios.model.ClientePatchRequest patch = new com.proyecto.servicios.model.ClientePatchRequest();
        patch.setSegundoNombre("Eduardo");
        patch.setApellidoPaterno("Ramirez");
        patch.setApellidoMaterno("Sanchez");
        patch.setEstadoCivil(com.proyecto.servicios.enums.EstadoCivil.SOLTERO);
        patch.setTelefonoAlternativo("5599887766");
        patch.setOcupacion("Ingeniero");
        patch.setEmpresa("Tech Corp");
        patch.setIngresoMensual(new BigDecimal("35000.00"));
        patch.setCorreo("nuevo_carlos@mail.com");

        DomicilioRequest dReq = DomicilioRequest.builder()
                .calle("Av Siempre Viva")
                .numeroExterior("742")
                .numeroInterior("A")
                .colonia("Springfield")
                .municipio("Centro")
                .estado("CDMX")
                .codigoPostal("01000")
                .pais("mex")
                .build();
        patch.setDomicilio(dReq);

        ClienteResponse resp = clienteService.patchCliente(1L, patch);
        assertNotNull(resp);
        assertEquals("nuevo_carlos@mail.com", resp.getCorreo());

        // Patch con correo duplicado
        when(clienteRepository.existsByCorreo("duplicado@mail.com")).thenReturn(true);
        com.proyecto.servicios.model.ClientePatchRequest patchDup = new com.proyecto.servicios.model.ClientePatchRequest();
        patchDup.setCorreo("duplicado@mail.com");
        assertThrows(DuplicateResourceException.class, () -> clienteService.patchCliente(1L, patchDup));
    }

    @Test
    @DisplayName("Baja lÃ³gica sin usuario y sin cuentas asociadas")
    void testBajaLogicaSinUsuarioNiCuentas() {
        Cliente cliente = Cliente.builder().id(1L).activo(true).usuario(null).cuentas(null).build();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));

        com.proyecto.servicios.model.GenericResponse resp = clienteService.bajaLogicaCliente(1L);
        assertEquals(0, resp.getCodigo());
        assertFalse(cliente.getActivo());
    }

    @Test
    @DisplayName("Registrar cliente con PIN en blanco, pais nulo y biometria con strings en blanco")
    void testRegistrarClienteCamposEnBlanco() {
        registroRequest.setPin("   ");
        registroRequest.getDomicilio().setPais(null); // rama default "MEX"
        registroRequest.setFotoRostroBase64("   ");
        registroRequest.setTemplateDactilarBase64("   ");

        when(clienteRepository.existsByCurp(anyString())).thenReturn(false);
        when(clienteRepository.existsByRfc(anyString())).thenReturn(false);
        when(clienteRepository.existsByCorreo(anyString())).thenReturn(false);
        when(generadorCuentaUtil.generarNumeroCuenta(anyString())).thenReturn("9080123456");
        when(cuentaRepository.existsByNumeroCuenta(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> {
            Cliente c = i.getArgument(0);
            c.setId(10L);
            return c;
        });

        ClienteResponse resp = clienteService.registrarCliente(registroRequest);
        assertNotNull(resp);
    }

    @Test
    @DisplayName("Actualizar cliente con mismo correo, cliente sin domicilio previo y cuenta con estatus nulo")
    void testActualizarClienteCasosBorde() {
        Cuenta ctaSinEstatus = Cuenta.builder()
                .id(1L)
                .numeroCuenta("9080111122223333")
                .estatus(null)
                .activa(true)
                .build();

        Cliente clienteSinDom = Cliente.builder()
                .id(1L)
                .nombre("Pedro")
                .activo(true)
                .correo("pedro@mail.com")
                .domicilio(null) // sin domicilio previo
                .cuentas(List.of(ctaSinEstatus))
                .build();

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(clienteSinDom));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteActualizaRequest actReq = ClienteActualizaRequest.builder()
                .id(1L)
                .nombre("Pedro")
                .correo("PEDRO@MAIL.COM") // mismo correo normalizado
                .domicilio(DomicilioRequest.builder().calle("Calle 1").numeroExterior("2").build())
                .build();

        ClienteResponse resp = clienteService.actualizarCliente(1L, actReq);
        assertNotNull(resp);
        assertNull(resp.getCuentas().get(0).getEstatus());

        // Ahora con domicilio ya existente (cubre dom == null es false en linea 187)
        clienteSinDom.setDomicilio(new com.proyecto.servicios.entity.sf.Domicilio());
        assertNotNull(clienteService.actualizarCliente(1L, actReq));
    }

    @Test
    @DisplayName("Patch cliente con cliente inactivo, solo RFC provisto, y campos en blanco o sin usuario")
    void testPatchClienteCasosBorde() {
        // 1. Cliente inactivo lanza BusinessRuleException
        Cliente inactivo = Cliente.builder().id(2L).activo(false).build();
        when(clienteRepository.findById(2L)).thenReturn(Optional.of(inactivo));
        com.proyecto.servicios.model.ClientePatchRequest patchInactivo = new com.proyecto.servicios.model.ClientePatchRequest();
        assertThrows(BusinessRuleException.class, () -> clienteService.patchCliente(2L, patchInactivo));

        // 2. Solo RFC no nulo (CURP nulo)
        Cliente activo = Cliente.builder().id(3L).activo(true).correo("activo@mail.com").build();
        when(clienteRepository.findById(3L)).thenReturn(Optional.of(activo));
        com.proyecto.servicios.model.ClientePatchRequest patchRfc = new com.proyecto.servicios.model.ClientePatchRequest();
        patchRfc.setRfc("RFC123456789");
        assertThrows(BusinessRuleException.class, () -> clienteService.patchCliente(3L, patchRfc));

        // 3. Patch con correo en blanco, o mismo correo, cliente sin usuario y con pais nulo
        Cliente activoSinUsuarioYDom = Cliente.builder().id(4L).activo(true).correo("activo@mail.com").usuario(null).domicilio(null).build();
        when(clienteRepository.findById(4L)).thenReturn(Optional.of(activoSinUsuarioYDom));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        com.proyecto.servicios.model.ClientePatchRequest patchVacio = new com.proyecto.servicios.model.ClientePatchRequest();
        patchVacio.setCorreo("   "); // en blanco
        patchVacio.setDomicilio(DomicilioRequest.builder().pais(null).build()); // pais explÃ­citamente nulo cubre linea 293
        assertNotNull(clienteService.patchCliente(4L, patchVacio));

        // Domicilio ya existente en cliente cubre linea 267 cuando dom != null
        activoSinUsuarioYDom.setDomicilio(new com.proyecto.servicios.entity.sf.Domicilio());
        assertNotNull(clienteService.patchCliente(4L, patchVacio));

        // Cambio de correo en cliente sin usuario cubre linea 259
        when(clienteRepository.existsByCorreo("diferente@mail.com")).thenReturn(false);
        com.proyecto.servicios.model.ClientePatchRequest patchNuevoCorreo = new com.proyecto.servicios.model.ClientePatchRequest();
        patchNuevoCorreo.setCorreo("diferente@mail.com");
        assertNotNull(clienteService.patchCliente(4L, patchNuevoCorreo));

        // Mismo correo (cubre rama falsa en lÃ­nea 254: !correoPatch.equalsIgnoreCase(cliente.getCorreo()) == false)
        com.proyecto.servicios.model.ClientePatchRequest patchMismoCorreo = new com.proyecto.servicios.model.ClientePatchRequest();
        patchMismoCorreo.setCorreo("DIFERENTE@MAIL.COM");
        assertNotNull(clienteService.patchCliente(4L, patchMismoCorreo));

        // Cliente con correo nulo en BD actualizando a nuevo correo
        activoSinUsuarioYDom.setCorreo(null);
        when(clienteRepository.existsByCorreo("primer.correo@mail.com")).thenReturn(false);
        com.proyecto.servicios.model.ClientePatchRequest patchPrimerCorreo = new com.proyecto.servicios.model.ClientePatchRequest();
        patchPrimerCorreo.setCorreo("primer.correo@mail.com");
        assertNotNull(clienteService.patchCliente(4L, patchPrimerCorreo));
    }
}

