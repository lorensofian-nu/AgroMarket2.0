package com.agromarket.controllers;

import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductorProductoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    @WithMockUser(username = "comprador@agromarket.test", roles = "COMPRADOR")
    void compradorNoPuedeAccederAPanelProductor() throws Exception {
        mockMvc.perform(get("/productor/productos"))
                .andExpect(status().isForbidden());
    }

    @Test
    void productorPuedeListarYCrearProducto() throws Exception {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Elena Ruiz");
        reg.setCorreo("elena@agromarket.test");
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);

        mockMvc.perform(get("/productor/productos")
                        .with(user("elena@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/productos"));

        mockMvc.perform(multipart("/productor/productos")
                        .with(csrf())
                        .with(user("elena@agromarket.test").roles("PRODUCTOR"))
                        .param("nombre", "Aguacate Hass")
                        .param("descripcion", "Aguacate tipo exportación.")
                        .param("categoriaId", String.valueOf(cat.getId()))
                        .param("precio", "6500")
                        .param("unidadVenta", "kg")
                        .param("cantidadDisponible", "40")
                        .param("departamento", "Antioquia")
                        .param("municipio", "Rionegro"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/productor/productos?creado"));
    }
}
