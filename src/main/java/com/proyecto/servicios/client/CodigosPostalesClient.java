package com.proyecto.servicios.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Cliente de la API pública de códigos postales de México (SEPOMEX, sin token).
 * Se usa para verificar códigos postales reales y rellenar estado, municipio y colonias.
 */
@FeignClient(
        name = "codigosPostalesClient",
        url = "${codigos.postales.api.base-url:https://sepomex.kurenn.dev}"
)
public interface CodigosPostalesClient {

    @GetMapping(value = "/api/v1/zip_codes")
    String consultarCodigoPostalRaw(@RequestParam("zip_code") String codigoPostal);
}
