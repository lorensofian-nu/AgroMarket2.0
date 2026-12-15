package com.agromarket.controllers;

import com.agromarket.dto.RegistroForm;
import com.agromarket.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.CoreMatchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PerfilControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Test
    void perfilMuestraCambioDeContrasenaDiscreto() throws Exception {
        registrarUsuario("perfil_discreto@agromarket.test");

        mockMvc.perform(get("/perfil")
                        .with(user("perfil_discreto@agromarket.test").roles("COMPRADOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil/index"))
                .andExpect(content().string(containsString("password-discreet")))
                .andExpect(content().string(containsString("Cambiar contraseña")));
    }

    @Test
    void passwordActualIncorrectaReabreSeccionConError() throws Exception {
        registrarUsuario("perfil_error@agromarket.test");

        mockMvc.perform(post("/perfil/password")
                        .with(csrf())
                        .with(user("perfil_error@agromarket.test").roles("COMPRADOR"))
                        .param("passwordActual", "incorrecta")
                        .param("nuevaPassword", "nueva123")
                        .param("confirmarPassword", "nueva123"))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil/index"))
                .andExpect(model().attributeExists("errorPassword"))
                .andExpect(content().string(containsString("password-discreet")));
    }

    private void registrarUsuario(String correo) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Usuario Perfil");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(true);
        reg.setRolProductor(false);
        usuarioService.registrar(reg);
    }
}
