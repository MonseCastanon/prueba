package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.mongo.CatProductoDocument;
import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.model.response.HistorialCompraResponse;
import com.proyecto.servicios.model.response.HistorialPaginaResponse;
import com.proyecto.servicios.repositorys.mongo.CatProductoMongoRepository;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import com.proyecto.servicios.service.CatProductoMongoAdapter;
import com.proyecto.servicios.service.HistorialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HistorialServiceImpl implements HistorialService {

    static final int TAMANO_MAXIMO = 50;

    private final TransaccionRepository transaccionRepository;
    private final CatProductoMongoRepository catalogoRepository;

    @Autowired(required = false)
    private CatProductoMongoAdapter mongoAdapter;

    public HistorialServiceImpl(TransaccionRepository transaccionRepository,
                                CatProductoMongoRepository catalogoRepository) {
        this.transaccionRepository = transaccionRepository;
        this.catalogoRepository = catalogoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public HistorialPaginaResponse obtenerComprasExitosas(Long usuarioId, int pagina, int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new IllegalArgumentException(
                    "Paginación inválida: page >= 0 y size entre 1 y " + TAMANO_MAXIMO);
        }

        Page<Transaccion> resultado = transaccionRepository
                .findByCuentaClienteUsuarioIdOrderByFechaCreacionDesc(
                        usuarioId, PageRequest.of(pagina, tamano));

        Map<Integer, java.util.Optional<CatProductoDocument>> productos = new HashMap<>();
        List<HistorialCompraResponse> contenido = resultado.getContent().stream()
                .map(tx -> aRespuesta(tx, productos))
                .toList();

        return new HistorialPaginaResponse(contenido, resultado.getNumber(), resultado.getSize(),
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    private HistorialCompraResponse aRespuesta(Transaccion tx, Map<Integer, java.util.Optional<CatProductoDocument>> productos) {
        java.util.Optional<CatProductoDocument> prod = productos.computeIfAbsent(tx.getIdProducto(), this::buscarProducto);
        String descripcion = prod
                .map(CatProductoDocument::getProducto)
                .filter(nombre -> !nombre.isBlank())
                .orElse("Producto " + tx.getIdProducto());
        String legend = prod
                .map(CatProductoDocument::getLegend)
                .filter(texto -> !texto.isBlank())
                .map(String::trim)
                .orElse(null);
        String estadoStr = tx.getEstado() != null ? tx.getEstado().name() : "PENDIENTE";
        return new HistorialCompraResponse(
                tx.getId(),
                tx.getReferenciaEnmascarada(),
                tx.getMonto(),
                tx.getFechaEnvio() != null ? tx.getFechaEnvio() : tx.getFechaCreacion(),
                tx.getAutorizacionProveedor(),
                tx.getIdProducto(),
                descripcion,
                estadoStr,
                legend);
    }

    private java.util.Optional<CatProductoDocument> buscarProducto(Integer idProducto) {
        java.util.Optional<CatProductoDocument> encontrado = mongoAdapter != null
                ? mongoAdapter.findByIdProducto(idProducto)
                : java.util.Optional.empty();
        return encontrado.or(() -> catalogoRepository.findByIdProducto(idProducto));
    }
}
