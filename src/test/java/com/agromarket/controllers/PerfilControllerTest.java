package com.agromarket.controllers;

import com.agromarket.dto.RegistroForm;
import com.agromarket.services.CloudinaryService;
import com.agromarket.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import static org.hamcrest.CoreMatchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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

    @MockitoBean
    private CloudinaryService cloudinaryService;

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

    @Test
    void subeFotoDePerfilYSeMuestraEnElPerfil() throws Exception {
        registrarUsuario("perfil_foto@agromarket.test");
        when(cloudinaryService.subirImagen(any(MultipartFile.class), eq("agromarket/perfiles"), eq("perfiles")))
                .thenReturn(new CloudinaryService.ImagenSubida(
                        "/uploads/perfiles/avatar-test.png", "local:perfiles/avatar-test.png"));
        byte[] pngHeader = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile foto = new MockMultipartFile("foto", "avatar.png", "image/png", pngHeader);

        try {
            mockMvc.perform(multipart("/perfil/foto")
                            .file(foto)
                            .with(csrf())
                            .with(user("perfil_foto@agromarket.test").roles("COMPRADOR")))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/perfil"))
                    .andExpect(flash().attributeExists("mensajeFoto"));

            mockMvc.perform(get("/perfil")
                            .with(user("perfil_foto@agromarket.test").roles("COMPRADOR")))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/uploads/perfiles/")))
                    .andExpect(content().string(containsString("Quitar foto")));
        } finally {
            usuarioService.eliminarFotoPerfil("perfil_foto@agromarket.test");
        }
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
