package com.proyecto.servicios.service.Impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.client.CodigosPostalesClient;
import com.proyecto.servicios.client.MexicoGeografiaClient;
import com.proyecto.servicios.entity.sf.CodigoPostalCatalogo;
import com.proyecto.servicios.entity.sf.EstadoCatalogo;
import com.proyecto.servicios.entity.sf.Pais;
import com.proyecto.servicios.exception.ResourceNotFoundException;
import com.proyecto.servicios.model.dto.EstadoDto;
import com.proyecto.servicios.model.dto.EstadoMunicipiosDto;
import com.proyecto.servicios.repositorys.sf.CodigoPostalRepository;
import com.proyecto.servicios.repositorys.sf.EstadoRepository;
import com.proyecto.servicios.repositorys.sf.PaisRepository;
import com.proyecto.servicios.service.CatalogoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@SuppressWarnings({"java:S120", "squid:S120"})
public class CatalogoServiceImpl implements CatalogoService {

    private static final Logger log = LoggerFactory.getLogger(CatalogoServiceImpl.class);

    private final PaisRepository paisRepository;
    private final EstadoRepository estadoRepository;
    private final CodigoPostalRepository codigoPostalRepository;
    private final MexicoGeografiaClient mexicoGeografiaClient;
    private final ObjectMapper objectMapper;

    @Lazy
    @Autowired
    private CatalogoService self;

    @Autowired(required = false)
    private CodigosPostalesClient codigosPostalesClient;

    public CatalogoServiceImpl(PaisRepository paisRepository,
            EstadoRepository estadoRepository,
            CodigoPostalRepository codigoPostalRepository,
            MexicoGeografiaClient mexicoGeografiaClient,
            ObjectMapper objectMapper) {
        this.paisRepository = paisRepository;
        this.estadoRepository = estadoRepository;
        this.codigoPostalRepository = codigoPostalRepository;
        this.mexicoGeografiaClient = mexicoGeografiaClient;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pais> obtenerPaises() {
        return paisRepository.findByActivoTrue();
    }

    @Override
    @Cacheable(value = "catalogoEstadosMexico")
    public List<EstadoDto> obtenerEstadosMexico() {
        log.info("Consultando catálogo de estados de México desde API externa...");
        try {
            String rawJson = mexicoGeografiaClient.obtenerEstadosRaw();
            if (rawJson == null || rawJson.trim().isEmpty()) {
                throw new ResourceNotFoundException("No se recibieron datos de estados desde el servicio externo");
            }
            List<EstadoDto> estados = objectMapper.readValue(rawJson, new TypeReference<List<EstadoDto>>() {
            });
            if (estados == null || estados.isEmpty()) {
                throw new ResourceNotFoundException("No se pudieron procesar los estados desde el servicio externo");
            }
            return estados;
        } catch (ResourceNotFoundException rnfe) {
            log.warn("Fallo al procesar estados desde servicio externo: {}", rnfe.getMessage());
            throw rnfe;
        } catch (Exception e) {
            log.error("Error al consumir API externa de estados de México: {}", e.getMessage());
            throw new ResourceNotFoundException("Error al consultar el catálogo externo de estados: " + e.getMessage());
        }
    }

    @Override
    @Cacheable(value = "catalogoMunicipiosMexico")
    public Map<String, List<String>> obtenerTodosLosMunicipios() {
        log.info("Consultando catálogo completo de municipios desde API externa...");
        try {
            String rawJson = mexicoGeografiaClient.obtenerEstadosConMunicipiosRaw();
            if (rawJson == null || rawJson.trim().isEmpty()) {
                throw new ResourceNotFoundException("No se recibieron datos de municipios desde el servicio externo");
            }
            Map<String, List<String>> estadosMunicipios = objectMapper.readValue(rawJson, new TypeReference<Map<String, List<String>>>() {
            });
            if (estadosMunicipios == null || estadosMunicipios.isEmpty()) {
                throw new ResourceNotFoundException("No se pudieron procesar los municipios desde el servicio externo");
            }
            return estadosMunicipios;
        } catch (ResourceNotFoundException rnfe) {
            log.warn("Fallo al procesar municipios desde servicio externo: {}", rnfe.getMessage());
            throw rnfe;
        } catch (Exception e) {
            log.error("Error al consumir API externa de municipios de México: {}", e.getMessage());
            throw new ResourceNotFoundException("Error al consultar el catálogo externo de municipios: " + e.getMessage());
        }
    }

    @Override
    public EstadoMunicipiosDto obtenerMunicipiosPorEstado(String estadoParam) {
        if (estadoParam == null || estadoParam.trim().isEmpty()) {
            throw new ResourceNotFoundException("El parámetro de estado no puede estar vacío");
        }

        String normalizedQuery = normalizar(estadoParam);
        CatalogoService delegate = self != null ? self : this;
        Map<String, List<String>> todosLosMunicipios = delegate.obtenerTodosLosMunicipios();

        // 1. Búsqueda directa por coincidencia de nombre exacto o normalizado
        for (Map.Entry<String, List<String>> entry : todosLosMunicipios.entrySet()) {
            String stateKey = entry.getKey();
            if (normalizar(stateKey).equals(normalizedQuery)) {
                return EstadoMunicipiosDto.builder()
                        .estado(stateKey)
                        .totalMunicipios(entry.getValue().size())
                        .municipios(entry.getValue())
                        .build();
            }
        }

        // 2. Búsqueda por clave de entidad (ej. "09", "14") o abreviatura (ej. "CDMX", "JAL")
        EstadoMunicipiosDto resultadoPorClave = buscarPorClaveOAbreviatura(delegate.obtenerEstadosMexico(), todosLosMunicipios, normalizedQuery);
        if (resultadoPorClave != null) {
            return resultadoPorClave;
        }

        // 3. Búsqueda flexible por contención de texto (ej. "Michoacan" en "Michoacán de Ocampo")
        for (Map.Entry<String, List<String>> entry : todosLosMunicipios.entrySet()) {
            String stateKeyNormalized = normalizar(entry.getKey());
            if (stateKeyNormalized.contains(normalizedQuery) || normalizedQuery.contains(stateKeyNormalized)) {
                return EstadoMunicipiosDto.builder()
                        .estado(entry.getKey())
                        .totalMunicipios(entry.getValue().size())
                        .municipios(entry.getValue())
                        .build();
            }
        }

        throw new ResourceNotFoundException("No se encontraron municipios para el estado: " + estadoParam);
    }

    private EstadoMunicipiosDto buscarPorClaveOAbreviatura(List<EstadoDto> estadosInfo, Map<String, List<String>> todosLosMunicipios, String normalizedQuery) {
        for (EstadoDto estadoDto : estadosInfo) {
            String cveEnt = normalizar(estadoDto.getClaveEntidad());
            String cve = normalizar(estadoDto.getClave()).replace(".", "");
            String nom = normalizar(estadoDto.getNombre());

            if (cveEnt.equals(normalizedQuery) || cve.equals(normalizedQuery.replace(".", "")) || nom.equals(normalizedQuery)) {
                String targetStateNormalized = nom;
                for (Map.Entry<String, List<String>> entry : todosLosMunicipios.entrySet()) {
                    String stateKeyNormalized = normalizar(entry.getKey());
                    if (stateKeyNormalized.equals(targetStateNormalized)
                            || stateKeyNormalized.startsWith(targetStateNormalized)
                            || targetStateNormalized.startsWith(stateKeyNormalized)) {
                        return EstadoMunicipiosDto.builder()
                                .estado(entry.getKey())
                                .totalMunicipios(entry.getValue().size())
                                .municipios(entry.getValue())
                                .build();
                    }
                }
            }
        }
        return null;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EstadoCatalogo> obtenerEstadosPorPais(String codigoPaisIso) {
        if (codigoPaisIso == null || codigoPaisIso.isBlank()) {
            throw new ResourceNotFoundException("El código de país no puede estar vacío");
        }
        return estadoRepository.findByPaisCodigoIsoAlfa3AndActivoTrue(codigoPaisIso.trim().toUpperCase(Locale.ROOT));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CodigoPostalCatalogo> obtenerInformacionPorCodigoPostal(String codigoPostal) {
        if (codigoPostal == null || codigoPostal.isBlank()) {
            throw new ResourceNotFoundException("El código postal no puede estar vacío");
        }
        List<CodigoPostalCatalogo> list = codigoPostalRepository.findByCodigoPostalAndActivoTrue(codigoPostal.trim());
        if (list.isEmpty()) {
            list = consultarCodigoPostalExterno(codigoPostal.trim());
        }
        if (list.isEmpty()) {
            throw new ResourceNotFoundException("No se encontró información para el código postal: " + codigoPostal);
        }
        return list;
    }

    private static final Map<String, List<String>> CALLES_POR_CP = Map.of(
            "03940", List.of("Av. Insurgentes Sur", "Calle Minerva", "Calle Febo", "Calle Mercaderes", "Calle Sagredo", "Calle Barranca del Muerto", "Av. Revolución"),
            "06000", List.of("Av. Francisco I. Madero", "Calle 5 de Mayo", "Calle Tacuba", "Av. 16 de Septiembre", "Calle Donceles", "Calle República de Guatemala", "Av. Juárez"),
            "01000", List.of("Av. Revolución", "Av. Altavista", "Calle de la Amargura", "Av. Insurgentes Sur", "Calle Frontera", "Av. de la Paz"),
            "44100", List.of("Av. Juárez", "Av. Hidalgo", "Av. 16 de Septiembre", "Paseo Alcalde", "Calle Morelos", "Calle Pedro Moreno", "Av. Vallarta"),
            "64000", List.of("Av. Constitución", "Av. Benito Juárez", "Calle Morelos", "Av. Padre Mier", "Calle Zaragoza", "Av. Pino Suárez", "Av. Madero")
    );

    private static final List<String> CATALOGO_CALLES_NACIONAL = List.of(
            "Av. Insurgentes Sur",
            "Av. Insurgentes Norte",
            "Av. Paseo de la Reforma",
            "Av. Universidad",
            "Av. Revolución",
            "Av. Chapultepec",
            "Av. División del Norte",
            "Av. Constituyentes",
            "Av. Patriotismo",
            "Av. Lázaro Cárdenas",
            "Av. Vallarta",
            "Av. Adolfo López Mateos",
            "Av. Juárez",
            "Av. Hidalgo",
            "Av. Morelos",
            "Av. Independencia",
            "Av. 16 de Septiembre",
            "Av. 5 de Mayo",
            "Av. 20 de Noviembre",
            "Av. Madero",
            "Av. Benito Juárez",
            "Av. Álvaro Obregón",
            "Av. Cuauhtémoc",
            "Av. Coyoacán",
            "Av. Miguel Ángel de Quevedo",
            "Av. Félix Cuevas",
            "Av. Xola",
            "Av. Viaducto Miguel Alemán",
            "Av. Río Churubusco",
            "Av. Río Mixcoac",
            "Av. Periférico Sur",
            "Av. Periférico Norte",
            "Av. Constitución",
            "Av. Garza Sada",
            "Av. Paseo de los Leones",
            "Av. Las Américas",
            "Av. Patria",
            "Av. López Portillo",
            "Calz. de Tlalpan",
            "Calz. Ignacio Zaragoza",
            "Calz. México-Tacuba",
            "Calz. de Guadalupe",
            "Blvd. Manuel Ávila Camacho",
            "Blvd. Adolfo López Mateos",
            "Blvd. Adolfo Ruiz Cortines",
            "Blvd. Bernardo Quintana",
            "Blvd. Díaz Ordaz",
            "Blvd. Miguel Alemán",
            "Calle Francisco I. Madero",
            "Calle Miguel Hidalgo",
            "Calle Benito Juárez",
            "Calle Morelos",
            "Calle Independencia",
            "Calle Ignacio Allende",
            "Calle Mariano Matamoros",
            "Calle Vicente Guerrero",
            "Calle Emiliano Zapata",
            "Calle Francisco Villa",
            "Calle Venustiano Carranza",
            "Calle Ignacio Zaragoza",
            "Calle Melchor Ocampo",
            "Calle José María Pino Suárez",
            "Calle Niños Héroes",
            "Calle Reforma",
            "Calle Libertad",
            "Calle Progreso",
            "Calle Aldama",
            "Calle Abasolo",
            "Calle Galeana",
            "Calle Rayón"
    );

    @Override
    public List<String> obtenerCalles(String codigoPostal, String colonia, String municipio, String estado) {
        Set<String> resultado = new LinkedHashSet<>();
        if (codigoPostal != null) {
            List<String> porCp = CALLES_POR_CP.get(codigoPostal.trim());
            if (porCp != null) {
                resultado.addAll(porCp);
            }
        }
        resultado.addAll(CATALOGO_CALLES_NACIONAL);
        return new ArrayList<>(resultado);
    }

    private List<CodigoPostalCatalogo> consultarCodigoPostalExterno(String codigoPostal) {
        if (codigosPostalesClient == null) {
            return List.of();
        }
        try {
            String raw = codigosPostalesClient.consultarCodigoPostalRaw(codigoPostal);
            if (raw == null || raw.isBlank()) {
                return List.of();
            }
            JsonNode root = objectMapper.readTree(raw);
            List<CodigoPostalCatalogo> sepomexList = parsearRespuestaSepomex(root, codigoPostal);
            if (!sepomexList.isEmpty()) {
                return sepomexList;
            }
            return parsearRespuestaSimple(root, codigoPostal);
        } catch (Exception e) {
            log.warn("No fue posible consultar la API externa de códigos postales para {}: {}", codigoPostal, e.getMessage());
            return List.of();
        }
    }

    private List<CodigoPostalCatalogo> parsearRespuestaSepomex(JsonNode root, String codigoPostal) {
        JsonNode zipCodes = root.path("zip_codes");
        if (!zipCodes.isArray() || zipCodes.isEmpty()) {
            return List.of();
        }
        List<CodigoPostalCatalogo> resultado = new ArrayList<>();
        for (JsonNode item : zipCodes) {
            String estado = normalizarNombreEstado(item.path("d_estado").asText("").trim());
            String municipio = item.path("d_mnpio").asText("").trim();
            String colonia = item.path("d_asenta").asText("").trim();
            if (!estado.isEmpty() && !municipio.isEmpty()) {
                EstadoCatalogo estadoCat = EstadoCatalogo.builder().nombre(estado).build();
                resultado.add(construirCp(estadoCat, codigoPostal, municipio, colonia));
            }
        }
        return resultado;
    }

    private List<CodigoPostalCatalogo> parsearRespuestaSimple(JsonNode root, String codigoPostal) {
        String estado = normalizarNombreEstado(root.path("estado").asText("").trim());
        String municipio = root.path("municipio").asText("").trim();
        if (estado.isEmpty() || municipio.isEmpty()) {
            return List.of();
        }
        EstadoCatalogo estadoCat = EstadoCatalogo.builder().nombre(estado).build();
        List<CodigoPostalCatalogo> resultado = new ArrayList<>();
        JsonNode colonias = root.path("colonias");
        if (colonias.isArray()) {
            for (JsonNode c : colonias) {
                resultado.add(construirCp(estadoCat, codigoPostal, municipio, c.asText("").trim()));
            }
        }
        if (resultado.isEmpty()) {
            resultado.add(construirCp(estadoCat, codigoPostal, municipio, ""));
        }
        return resultado;
    }

    private String normalizarNombreEstado(String estadoRaw) {
        if (estadoRaw == null || estadoRaw.isBlank()) {
            return "";
        }
        String norm = normalizar(estadoRaw);
        if ("distrito federal".equals(norm) || "ciudad de mexico".equals(norm)) {
            return "Ciudad de México";
        }
        if ("mexico".equals(norm) || "estado de mexico".equals(norm)) {
            return "Estado de México";
        }
        return estadoRaw.trim();
    }

    private CodigoPostalCatalogo construirCp(EstadoCatalogo estado, String cp, String municipio, String colonia) {
        return CodigoPostalCatalogo.builder()
                .estado(estado)
                .codigoPostal(cp)
                .municipioAlcaldia(municipio)
                .colonia(colonia)
                .activo(true)
                .build();
    }

    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String normalized = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }
}
