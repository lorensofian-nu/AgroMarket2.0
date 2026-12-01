package com.agromarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Formulario para la edición del perfil propio del usuario autenticado.
 */
public class PerfilForm {

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String nombre;

    @Size(max = 20, message = "El teléfono no puede superar los 20 caracteres.")
    private String telefono;

    @Size(max = 80, message = "El departamento no puede superar los 80 caracteres.")
    private String departamento;

    @Size(max = 80, message = "El municipio no puede superar los 80 caracteres.")
    private String municipio;

    @Size(max = 120, message = "El nombre de la finca no puede superar los 120 caracteres.")
    private String nombreFinca;

    @Size(max = 500, message = "La descripción no puede superar los 500 caracteres.")
    private String descripcionFinca;

    @Size(max = 80, message = "El departamento de la finca no puede superar los 80 caracteres.")
    private String departamentoFinca;

    @Size(max = 80, message = "El municipio de la finca no puede superar los 80 caracteres.")
    private String municipioFinca;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getMunicipio() {
        return municipio;
    }

    public void setMunicipio(String municipio) {
        this.municipio = municipio;
    }

    public String getNombreFinca() {
        return nombreFinca;
    }

    public void setNombreFinca(String nombreFinca) {
        this.nombreFinca = nombreFinca;
    }

    public String getDescripcionFinca() {
        return descripcionFinca;
    }

    public void setDescripcionFinca(String descripcionFinca) {
        this.descripcionFinca = descripcionFinca;
    }

    public String getDepartamentoFinca() {
        return departamentoFinca;
    }

    public void setDepartamentoFinca(String departamentoFinca) {
        this.departamentoFinca = departamentoFinca;
    }

    public String getMunicipioFinca() {
        return municipioFinca;
    }

    public void setMunicipioFinca(String municipioFinca) {
        this.municipioFinca = municipioFinca;
    }
}
