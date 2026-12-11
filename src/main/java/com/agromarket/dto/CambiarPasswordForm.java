package com.agromarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Formulario para cambiar la contraseña del usuario autenticado.
 */
public class CambiarPasswordForm {

    @NotBlank(message = "Ingresa tu contraseña actual.")
    private String passwordActual;

    @NotBlank(message = "Ingresa la nueva contraseña.")
    @Size(min = 6, max = 100, message = "La nueva contraseña debe tener al menos 6 caracteres.")
    private String nuevaPassword;

    @NotBlank(message = "Confirma la nueva contraseña.")
    private String confirmarPassword;

    public String getPasswordActual() {
        return passwordActual;
    }

    public void setPasswordActual(String passwordActual) {
        this.passwordActual = passwordActual;
    }

    public String getNuevaPassword() {
        return nuevaPassword;
    }

    public void setNuevaPassword(String nuevaPassword) {
        this.nuevaPassword = nuevaPassword;
    }

    public String getConfirmarPassword() {
        return confirmarPassword;
    }

    public void setConfirmarPassword(String confirmarPassword) {
        this.confirmarPassword = confirmarPassword;
    }
}
