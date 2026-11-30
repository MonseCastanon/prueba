package com.proyecto.servicios.controller;

import com.proyecto.servicios.config.security.SecurityUtils;
import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.response.HistorialPaginaResponse;
import com.proyecto.servicios.service.HistorialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/historial")
@Tag(name = "Historial", description = "Consulta de compras exitosas del usuario autenticado")
@SecurityRequirement(name = "bearerAuth")
public class HistorialController {

    private final HistorialService historialService;

    public HistorialController(HistorialService historialService) {
        this.historialService = historialService;
    }

    @GetMapping(value = "/compras", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    @Operation(summary = "Historial paginado de compras EXITOSAS del usuario autenticado")
    public ResponseEntity<ApiResponse<HistorialPaginaResponse>> compras(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {

        Long usuarioId = SecurityUtils.getAuthenticatedUserId();
        HistorialPaginaResponse respuesta = historialService.obtenerComprasExitosas(usuarioId, page, size);
        return ResponseEntity.ok(ApiResponse.exito(HttpStatus.OK.value(), "Historial de compras", respuesta));
    }
}
