package com.proyecto.servicios.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.client.MexicoGeografiaClient;
import com.proyecto.servicios.entity.sf.Pais;
import com.proyecto.servicios.exception.ResourceNotFoundException;
import com.proyecto.servicios.model.dto.EstadoDto;
import com.proyecto.servicios.model.dto.EstadoMunicipiosDto;
import com.proyecto.servicios.repositorys.sf.CodigoPostalRepository;
import com.proyecto.servicios.repositorys.sf.EstadoRepository;
import com.proyecto.servicios.repositorys.sf.PaisRepository;
import com.proyecto.servicios.service.Impl.CatalogoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceImplTest {

    @Mock
    private PaisRepository paisRepository;

    @Mock
    private EstadoRepository estadoRepository;

    @Mock
    private CodigoPostalRepository codigoPostalRepository;

    @Mock
    private MexicoGeografiaClient mexicoGeografiaClient;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private CatalogoServiceImpl catalogoService;

    private String estadosJsonMock;
    private String municipiosJsonMock;

    @BeforeEach
    void setUp() {
        estadosJsonMock = """
                [
                    {"cve_ent": "09", "clave": "CDMX", "nombre": "CIUDAD DE MÉXICO"},
                    {"cve_ent": "14", "clave": "Jal.", "nombre": "JALISCO"},
                    {"cve_ent": "19", "clave": "NL", "nombre": "NUEVO LEÓN"}
                ]
                """;

        municipiosJsonMock = """
                {
                    "Ciudad de México": ["Cuauhtémoc", "Benito Juárez", "Coyoacán"],
                    "Jalisco": ["Guadalajara", "Zapopan", "Tlaquepaque"],
                    "Nuevo León": ["Monterrey", "San Pedro Garza García", "Guadalupe"]
                }
                """;
    }

    @Test
    @DisplayName("Debe conservar el catálogo de países desde base de datos")
    void testObtenerPaises() {
        List<Pais> paises = List.of(new Pais(1L, "MEX", "MEXICO", true));
        when(paisRepository.findByActivoTrue()).thenReturn(paises);

        List<Pais> resultado = catalogoService.obtenerPaises();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals("MEX", resultado.get(0).getCodigoIsoAlfa3());
        verify(paisRepository, times(1)).findByActivoTrue();
    }

    @Test
    @DisplayName("Debe obtener estados de México consumiendo el cliente Feign de la API externa")
    void testObtenerEstadosMexico() {
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(estadosJsonMock);

        List<EstadoDto> resultado = catalogoService.obtenerEstadosMexico();

        assertNotNull(resultado);
        assertEquals(3, resultado.size());
        assertEquals("09", resultado.get(0).getClaveEntidad());
        assertEquals("CDMX", resultado.get(0).getClave());
        verify(mexicoGeografiaClient, times(1)).obtenerEstadosRaw();
    }

    @Test
    @DisplayName("Debe obtener todos los municipios agrupados por estado desde API externa")
    void testObtenerTodosLosMunicipios() {
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosJsonMock);

        Map<String, List<String>> resultado = catalogoService.obtenerTodosLosMunicipios();

        assertNotNull(resultado);
        assertEquals(3, resultado.size());
        assertTrue(resultado.containsKey("Jalisco"));
        assertEquals(3, resultado.get("Jalisco").size());
        verify(mexicoGeografiaClient, times(1)).obtenerEstadosConMunicipiosRaw();
    }

    @Test
    @DisplayName("Debe buscar municipios por nombre de estado ignorando mayúsculas y acentos")
    void testObtenerMunicipiosPorEstado_PorNombre() {
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosJsonMock);

        EstadoMunicipiosDto resultado = catalogoService.obtenerMunicipiosPorEstado("nuevo leon");

        assertNotNull(resultado);
        assertEquals("Nuevo León", resultado.getEstado());
        assertEquals(3, resultado.getTotalMunicipios());
        assertTrue(resultado.getMunicipios().contains("Monterrey"));
    }

    @Test
    @DisplayName("Debe buscar municipios por abreviatura o clave de estado (ej. CDMX)")
    void testObtenerMunicipiosPorEstado_PorClave() {
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosJsonMock);
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(estadosJsonMock);

        EstadoMunicipiosDto resultado = catalogoService.obtenerMunicipiosPorEstado("CDMX");

        assertNotNull(resultado);
        assertEquals("Ciudad de México", resultado.getEstado());
        assertEquals(3, resultado.getTotalMunicipios());
        assertTrue(resultado.getMunicipios().contains("Benito Juárez"));
    }

    @Test
    @DisplayName("Debe lanzar ResourceNotFoundException si el estado no existe")
    void testObtenerMunicipiosPorEstado_NoEncontrado() {
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosJsonMock);
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(estadosJsonMock);

        assertThrows(ResourceNotFoundException.class, () -> {
            catalogoService.obtenerMunicipiosPorEstado("EstadoInexistente");
        });
    }

    @Test
    @DisplayName("Obtener municipios por estado falla si el parámetro es nulo o vacío")
    void testObtenerMunicipiosPorEstado_ParametroInvalido() {
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerMunicipiosPorEstado(null));
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerMunicipiosPorEstado("   "));
    }

    @Test
    @DisplayName("Obtener municipios por coincidencia parcial de texto")
    void testObtenerMunicipiosPorEstado_CoincidenciaParcial() {
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosJsonMock);
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(estadosJsonMock);

        EstadoMunicipiosDto resultado = catalogoService.obtenerMunicipiosPorEstado("Jal");
        assertNotNull(resultado);
        assertEquals("Jalisco", resultado.getEstado());
    }

    @Test
    @DisplayName("Obtener estados México falla si la API externa retorna vacío o nulo")
    void testObtenerEstadosMexico_Vacio() {
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn("   ");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosMexico());
    }

    @Test
    @DisplayName("Obtener todos los municipios falla si la API externa retorna vacío o nulo")
    void testObtenerTodosLosMunicipios_Vacio() {
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(null);
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerTodosLosMunicipios());
    }

    @Test
    @DisplayName("Obtener estados por código de país exitoso")
    void testObtenerEstadosPorPais() {
        when(estadoRepository.findByPaisCodigoIsoAlfa3AndActivoTrue("MEX"))
                .thenReturn(List.of(new com.proyecto.servicios.entity.sf.EstadoCatalogo()));

        List<com.proyecto.servicios.entity.sf.EstadoCatalogo> list = catalogoService.obtenerEstadosPorPais("mex");
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    @Test
    @DisplayName("Obtener estados por país con ISO vacío lanza excepción")
    void testObtenerEstadosPorPais_Invalido() {
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosPorPais(null));
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosPorPais(""));
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosPorPais("   "));
    }

    @Test
    @DisplayName("Obtener información por código postal exitoso")
    void testObtenerInformacionPorCodigoPostal_Exitoso() {
        when(codigoPostalRepository.findByCodigoPostalAndActivoTrue("06600"))
                .thenReturn(List.of(new com.proyecto.servicios.entity.sf.CodigoPostalCatalogo()));

        List<com.proyecto.servicios.entity.sf.CodigoPostalCatalogo> list = catalogoService.obtenerInformacionPorCodigoPostal("06600");
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    @Test
    @DisplayName("Obtener información por código postal no encontrado o vacío lanza excepción")
    void testObtenerInformacionPorCodigoPostal_NoExiste() {
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerInformacionPorCodigoPostal(null));
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerInformacionPorCodigoPostal("   "));

        when(codigoPostalRepository.findByCodigoPostalAndActivoTrue("99999"))
                .thenReturn(java.util.Collections.emptyList());
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerInformacionPorCodigoPostal("99999"));
    }

    @Test
    @DisplayName("Obtener estados México con lista vacía o JSON malformado lanza excepción")
    void testObtenerEstadosMexico_CasosError() {
        // Lista vacía
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn("[]");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosMexico());

        // JSON malformado
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn("{invalid-json");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosMexico());
    }

    @Test
    @DisplayName("Obtener municipios con mapa vacío o JSON malformado lanza excepción")
    void testObtenerTodosLosMunicipios_CasosError() {
        // Mapa vacío
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn("{}");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerTodosLosMunicipios());

        // JSON malformado
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn("{invalid-json");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerTodosLosMunicipios());
    }

    @Test
    @DisplayName("Búsqueda de municipios por clave de entidad (cve_ent) y por contención de texto")
    void testObtenerMunicipiosPorClaveEntidadYContencion() {
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosJsonMock);
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(estadosJsonMock);

        // Búsqueda por cve_ent "09"
        EstadoMunicipiosDto resp1 = catalogoService.obtenerMunicipiosPorEstado("09");
        assertNotNull(resp1);
        assertEquals("Ciudad de México", resp1.getEstado());

        // Búsqueda por coincidencia de texto contenida (ej. "Leon")
        EstadoMunicipiosDto resp2 = catalogoService.obtenerMunicipiosPorEstado("Leon");
        assertNotNull(resp2);
        assertEquals("Nuevo León", resp2.getEstado());
    }

    @Test
    @DisplayName("CatalogoService casos de borde: self configurado, valores nulos y normalizar nulo")
    void testCatalogoCasosBorde() throws Exception {
        // 1. self != null
        org.springframework.test.util.ReflectionTestUtils.setField(catalogoService, "self", catalogoService);

        // 2. rawJson == null en estados y rawJson == "   " en municipios
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(null);
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosMexico());
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn("null");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerEstadosMexico());

        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn("   ");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerTodosLosMunicipios());
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn("null");
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerTodosLosMunicipios());

        // 3. normalizar(null)
        java.lang.reflect.Method normMethod = CatalogoServiceImpl.class.getDeclaredMethod("normalizar", String.class);
        normMethod.setAccessible(true);
        assertEquals("", normMethod.invoke(catalogoService, (String) null));

        // 4. Estados con campos nulos, matchesNombre, startsWith y bucle 139 sin retorno inmediato
        String estadosComplejos = """
                [
                    {"cve_ent": null, "clave": null, "nombre": null},
                    {"cve_ent": "88", "clave": "SIN_MATCH_MUN", "nombre": "Estado Sin Municipios Coincidentes"},
                    {"cve_ent": "99", "clave": "MICHOACAN", "nombre": "Michoacán de Ocampo"},
                    {"cve_ent": "77", "clave": "NLZ", "nombre": "Nuevo León"}
                ]
                """;
        String municipiosMich = """
                {
                    "Michoacán": ["Morelia", "Uruapan"],
                    "Nuevo León y Anexas": ["Monterrey"]
                }
                """;
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(estadosComplejos);
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosMich);

        // a) Búsqueda por nombre "Michoacán de Ocampo" (matchesNombre es true) donde target.startsWith(stateKey)
        EstadoMunicipiosDto resp1 = catalogoService.obtenerMunicipiosPorEstado("Michoacán de Ocampo");
        assertNotNull(resp1);
        assertEquals("Michoacán", resp1.getEstado());

        // b) Búsqueda por clave "NLZ" donde stateKey.startsWith(target) ("nuevo leon y anexas" empieza con "nuevo leon")
        EstadoMunicipiosDto resp2 = catalogoService.obtenerMunicipiosPorEstado("NLZ");
        assertNotNull(resp2);
        assertEquals("Nuevo León y Anexas", resp2.getEstado());

        // c) Búsqueda por clave "SIN_MATCH_MUN" donde el estado hace match en catálogo de estados pero NO en municipios (el bucle 139 termina sin retornar y cae al paso 3)
        assertThrows(ResourceNotFoundException.class, () -> catalogoService.obtenerMunicipiosPorEstado("SIN_MATCH_MUN"));

        // 5. Query contiene stateKey (normalizedQuery.contains(stateKeyNormalized))
        when(mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw()).thenReturn(municipiosJsonMock);
        when(mexicoGeografiaClient.obtenerEstadosRaw()).thenReturn(estadosJsonMock);
        EstadoMunicipiosDto respContiene = catalogoService.obtenerMunicipiosPorEstado("Zona metropolitana de Jalisco occidente");
        assertNotNull(respContiene);
        assertEquals("Jalisco", respContiene.getEstado());
    }

    @Test
    @DisplayName("Consulta código postal externo en formato SEPOMEX y normaliza Distrito Federal a Ciudad de México")
    void testConsultarCodigoPostalSepomexExterno() {
        com.proyecto.servicios.client.CodigosPostalesClient cpClient =
                mock(com.proyecto.servicios.client.CodigosPostalesClient.class);
        org.springframework.test.util.ReflectionTestUtils.setField(catalogoService, "codigosPostalesClient", cpClient);

        when(codigoPostalRepository.findByCodigoPostalAndActivoTrue("03940")).thenReturn(List.of());
        when(cpClient.consultarCodigoPostalRaw("03940")).thenReturn("""
                {
                  "zip_codes": [
                    {
                      "d_codigo": "03940",
                      "d_asenta": "Crédito Constructor",
                      "d_mnpio": "Benito Juárez",
                      "d_estado": "Distrito Federal"
                    }
                  ]
                }
                """);

        List<com.proyecto.servicios.entity.sf.CodigoPostalCatalogo> res =
                catalogoService.obtenerInformacionPorCodigoPostal("03940");

        assertEquals(1, res.size());
        assertEquals("Ciudad de México", res.get(0).getEstado().getNombre());
        assertEquals("Benito Juárez", res.get(0).getMunicipioAlcaldia());
        assertEquals("Crédito Constructor", res.get(0).getColonia());
    }

    @Test
    @DisplayName("Catálogo de calles prioriza calles por código postal y agrega catálogo nacional")
    void testObtenerCallesPorCodigoPostal() {
        List<String> callesCp = catalogoService.obtenerCalles("03940", "Crédito Constructor", "Benito Juárez", "Ciudad de México");
        assertNotNull(callesCp);
        assertFalse(callesCp.isEmpty());
        assertEquals("Av. Insurgentes Sur", callesCp.get(0));
        assertTrue(callesCp.contains("Calle Minerva"));

        List<String> callesGeneral = catalogoService.obtenerCalles(null, null, null, null);
        assertTrue(callesGeneral.size() >= 50);
    }
}
