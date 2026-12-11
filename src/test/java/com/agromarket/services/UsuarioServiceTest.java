package com.agromarket.services;

import com.agromarket.dto.CambiarPasswordForm;
import com.agromarket.dto.PerfilForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Rol;
import com.agromarket.entities.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registraUsuarioConMultiplesRolesYHashDeContrasena() {
        RegistroForm form = crearRegistroValido("dual@agromarket.test", true, true);

        Usuario guardado = usuarioService.registrar(form);

        assertNotNull(guardado.getId());
        assertEquals("dual@agromarket.test", guardado.getCorreo());
        assertNotEquals("clave123", guardado.getPassword());
        assertTrue(passwordEncoder.matches("clave123", guardado.getPassword()));
        assertTrue(guardado.tieneRol(Rol.COMPRADOR));
        assertTrue(guardado.tieneRol(Rol.PRODUCTOR));
        assertFalse(guardado.tieneRol(Rol.ADMINISTRADOR));
        assertNotNull(guardado.getPerfilProductor());
    }

    @Test
    void rechazaCorreoDuplicadoSinImportarMayusculas() {
        usuarioService.registrar(crearRegistroValido("unico@agromarket.test", true, false));

        RegistroForm duplicado = crearRegistroValido("UNICO@agromarket.test", true, false);
        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrar(duplicado));
    }

    @Test
    void rechazaRegistroSinRoles() {
        RegistroForm sinRoles = crearRegistroValido("sinrol@agromarket.test", false, false);
        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrar(sinRoles));
    }

    @Test
    void actualizaPerfilPropioYPerfilProductor() {
        usuarioService.registrar(crearRegistroValido("prod@agromarket.test", false, true));

        PerfilForm form = new PerfilForm();
        form.setNombre("Carlos Mendoza");
        form.setTelefono("3105551234");
        form.setDepartamento("Boyacá");
        form.setMunicipio("Tunja");
        form.setNombreFinca("Finca El Roble");
        form.setDescripcionFinca("Cultivo de papa y cebolla.");
        form.setDepartamentoFinca("Boyacá");
        form.setMunicipioFinca("Ventaquemada");

        Usuario actualizado = usuarioService.actualizarPerfil("prod@agromarket.test", form);

        assertEquals("Carlos Mendoza", actualizado.getNombre());
        assertEquals("Boyacá", actualizado.getDepartamento());
        assertEquals("Finca El Roble", actualizado.getPerfilProductor().getNombreFinca());
        assertEquals("Ventaquemada", actualizado.getPerfilProductor().getMunicipio());
    }

    @Test
    void cambiaContrasenaValidandoActualYConfirmacion() {
        usuarioService.registrar(crearRegistroValido("clave@agromarket.test", true, false));

        CambiarPasswordForm incorrecta = new CambiarPasswordForm();
        incorrecta.setPasswordActual("otraClave");
        incorrecta.setNuevaPassword("nueva123");
        incorrecta.setConfirmarPassword("nueva123");
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.cambiarPassword("clave@agromarket.test", incorrecta));

        CambiarPasswordForm valida = new CambiarPasswordForm();
        valida.setPasswordActual("clave123");
        valida.setNuevaPassword("nueva123");
        valida.setConfirmarPassword("nueva123");
        usuarioService.cambiarPassword("clave@agromarket.test", valida);

        Usuario actualizado = usuarioService.buscarPorCorreo("clave@agromarket.test");
        assertTrue(passwordEncoder.matches("nueva123", actualizado.getPassword()));
    }

    private RegistroForm crearRegistroValido(String correo, boolean comprador, boolean productor) {
        RegistroForm form = new RegistroForm();
        form.setNombre("Usuario Prueba");
        form.setCorreo(correo);
        form.setPassword("clave123");
        form.setConfirmarPassword("clave123");
        form.setTelefono("3001234567");
        form.setDepartamento("Antioquia");
        form.setMunicipio("Rionegro");
        form.setRolComprador(comprador);
        form.setRolProductor(productor);
        return form;
    }
}
