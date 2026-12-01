package com.agromarket.controllers;

import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.RegistroAuditoriaAdminRepository;
import com.agromarket.repositories.UsuarioRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private RegistroAuditoriaAdminRepository auditoriaRepository;

    @Test
    @WithMockUser(username = "comp@agromarket.test", roles = "COMPRADOR")
    void usuarioSinRolAdminRecibe403() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/usuarios")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/productos")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/categorias")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/solicitudes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reportes")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@agromarket.test", roles = "ADMINISTRADOR")
    void seisModulosRespondenOkParaAdministrador() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/usuarios")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/productos")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/categorias")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/solicitudes")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reportes")).andExpect(status().isOk());
    }

    @Test
    void adminGestionaUsuariosProductosCategoriasYRegistraAuditoria() throws Exception {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Laura Productora");
        reg.setCorreo("laura@agromarket.test");
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        Usuario usuario = usuarioService.registrar(reg);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm pForm = new ProductoForm();
        pForm.setNombre("Yuca Llanera");
        pForm.setDescripcion("Yuca fresca de cosecha.");
        pForm.setCategoriaId(cat.getId());
        pForm.setPrecio(new BigDecimal("2800"));
        pForm.setUnidadVenta("kg");
        pForm.setCantidadDisponible(60);
        pForm.setDepartamento("Meta");
        pForm.setMunicipio("Villavicencio");
        Producto producto = productoService.crear("laura@agromarket.test", pForm, List.of());

        mockMvc.perform(post("/admin/usuarios/" + usuario.getId() + "/estado")
                        .with(csrf())
                        .with(user("admin@agromarket.test").roles("ADMINISTRADOR"))
                        .param("activo", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/usuarios"));

        assertFalse(usuarioRepository.findById(usuario.getId()).orElseThrow().isActivo());

        mockMvc.perform(post("/admin/productos/" + producto.getId() + "/aprobar")
                        .with(csrf())
                        .with(user("admin@agromarket.test").roles("ADMINISTRADOR")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/productos"));

        assertEquals(EstadoProducto.DISPONIBLE, productoRepository.findById(producto.getId()).orElseThrow().getEstado());

        mockMvc.perform(post("/admin/categorias")
                        .with(csrf())
                        .with(user("admin@agromarket.test").roles("ADMINISTRADOR"))
                        .param("nombre", "Hierbas aromáticas")
                        .param("descripcion", "Manzanilla, menta y albahaca."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categorias"));

        assertTrue(categoriaRepository.existsByNombreIgnoreCase("Hierbas aromáticas"));
        assertTrue(auditoriaRepository.findTop20ByOrderByFechaDesc().size() >= 3);
    }
}
