package com.proyecto.servicios.service;

import com.proyecto.servicios.model.PagoServicioResponse;

/**
 * Envío del comprobante digital de pago por correo electrónico al cliente.
 */
public interface ComprobantePagoCorreoService {

    void enviarComprobante(String destinatario, PagoServicioResponse comprobante, String producto, String servicio, String leyenda);

    default void enviarComprobante(String destinatario, PagoServicioResponse comprobante, String producto, String servicio) {
        enviarComprobante(destinatario, comprobante, producto, servicio, comprobante != null ? comprobante.legend() : null);
    }
}
