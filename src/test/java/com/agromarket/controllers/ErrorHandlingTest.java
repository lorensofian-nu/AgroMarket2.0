package com.agromarket.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "prod@agromarket.test", roles = "PRODUCTOR")
    void productoInexistenteRetornaVistaDeErrorControlada() throws Exception {
        mockMvc.perform(get("/productor/productos/999999/editar"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Solicitud no válida")));
    }

    @Test
    void parametroConTipoIncorrectoRetorna400YNo500() throws Exception {
        mockMvc.perform(get("/catalogo").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Solicitud no válida")));
    }

    @Test
    @WithMockUser(username = "prod@agromarket.test", roles = "PRODUCTOR")
    void parametroObligatorioAusenteRetorna400YNo500() throws Exception {
        mockMvc.perform(get("/predicciones/comparar"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Solicitud no válida")));
    }

    @Test
    @WithMockUser(username = "prod@agromarket.test", roles = "PRODUCTOR")
    void identificadorNoNumericoRetorna400YNo500() throws Exception {
        mockMvc.perform(get("/predicciones/resultado/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"));
    }

    @Test
    @WithMockUser(username = "prod@agromarket.test", roles = "PRODUCTOR")
    void metodoHttpNoSoportadoRetorna405YNo500() throws Exception {
        mockMvc.perform(get("/productor/costos/1/costos"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Acción no disponible")));
    }

    @Test
    @WithMockUser(username = "prod@agromarket.test", roles = "PRODUCTOR")
    void subidaSinArchivoMultipartRetorna400YNo500() throws Exception {
        mockMvc.perform(post("/perfil/foto").with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"));
    }

    @Test
    @WithMockUser(username = "admin@agromarket.test", roles = "ADMINISTRADOR")
    void filtroConValorInvalidoRetorna400YNo500() throws Exception {
        mockMvc.perform(get("/admin/productos").param("estado", "NO_EXISTE"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"));
    }
}
