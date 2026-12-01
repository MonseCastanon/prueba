package com.proyecto.servicios.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Filtros opcionales para consultar el catálogo de calles y vialidades")
public class CatalogoCalleFiltroRequest {

    @Schema(description = "Código postal de 5 dígitos", example = "03940")
    private String codigoPostal;

    @Schema(description = "Colonia seleccionada", example = "Crédito Constructor")
    private String colonia;

    @Schema(description = "Municipio o alcaldía", example = "Benito Juárez")
    private String municipio;

    @Schema(description = "Entidad federativa", example = "Ciudad de México")
    private String estado;
}
