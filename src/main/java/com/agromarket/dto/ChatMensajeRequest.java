package com.agromarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Solicitud enviada desde el widget de chat AgroBot.
 */
public class ChatMensajeRequest {

    @NotBlank(message = "Escribe una consulta o criterio de búsqueda.")
    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres.")
    private String mensaje;

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
