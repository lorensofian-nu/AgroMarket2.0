package com.agromarket.controllers;

import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.services.ProductoService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.util.List;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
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

    @Autowired
    private ProductoService productoService;

    @Autowired
    private ProductoRepository productoRepository;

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

    @Test
    void vendedorVeBotonEliminarYEliminaSuProducto() throws Exception {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Borrar Ruiz");
        reg.setCorreo("borrar_controller@agromarket.test");
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm form = new ProductoForm();
        form.setNombre("Producto para borrar");
        form.setDescripcion("Publicacion de prueba para eliminacion.");
        form.setCategoriaId(cat.getId());
        form.setPrecio(new BigDecimal("4000"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(10);
        form.setDepartamento("Boyacá");
        form.setMunicipio("Tunja");
        Producto creado = productoService.crear("borrar_controller@agromarket.test", form, List.of());

        mockMvc.perform(get("/productor/productos")
                        .with(user("borrar_controller@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Eliminar")))
                .andExpect(content().string(containsString("/eliminar")));

        mockMvc.perform(post("/productor/productos/{id}/eliminar", creado.getId())
                        .with(csrf())
                        .with(user("borrar_controller@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/productor/productos"))
                .andExpect(flash().attributeExists("mensaje"));

        assertTrue(productoRepository.findById(creado.getId()).isEmpty());
    }
}
