package com.proyecto.servicios.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Cliente de la API externa y pública de códigos postales de México (basada en SEPOMEX, sin token).
 * Se usa como respaldo cuando el código postal no existe en el catálogo local.
 */
@FeignClient(
        name = "codigosPostalesClient",
        url = "${codigos.postales.api.base-url:https://api-codigos-postales.acrogenesis.com}"
)
public interface CodigosPostalesClient {

    @GetMapping(value = "/codigo_postal/{codigoPostal}")
    String consultarCodigoPostalRaw(@PathVariable("codigoPostal") String codigoPostal);
}
