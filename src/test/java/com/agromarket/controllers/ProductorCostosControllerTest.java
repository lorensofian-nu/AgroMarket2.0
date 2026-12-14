package com.agromarket.controllers;

import com.agromarket.dto.CicloForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.CicloProduccion;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.services.CostosProduccionService;
import com.agromarket.services.ProductoService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class ProductorCostosControllerTest {

    private static final String PRODUCTOR = "costos.web@agromarket.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CostosProduccionService costosService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    @WithMockUser(username = "comprador@agromarket.test", roles = "COMPRADOR")
    void compradorNoPuedeAccederACostos() throws Exception {
        mockMvc.perform(get("/productor/costos")).andExpect(status().isForbidden());
    }

    @Test
    void flujoCompletoDesdeLaWebRenderizaIndicadores() throws Exception {
        Producto producto = prepararProductor();

        mockMvc.perform(get("/productor/costos").with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/costos/index"));
        mockMvc.perform(get("/productor/costos/nuevo").with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(producto.getNombre())));

        mockMvc.perform(post("/productor/costos").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR"))
                        .param("productoId", producto.getId().toString())
                        .param("nombre", "Cosecha diciembre")
                        .param("fechaInicio", LocalDate.now().minusDays(60).toString()))
                .andExpect(status().is3xxRedirection());
        CicloProduccion ciclo = costosService.obtenerPanel(PRODUCTOR).ciclos().get(0).ciclo();
        String base = "/productor/costos/" + ciclo.getId();

        mockMvc.perform(post(base + "/costos").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR"))
                        .param("tipo", "INVERSION").param("categoria", "MAQUINARIA")
                        .param("descripcion", "Fumigadora").param("monto", "500000")
                        .param("fecha", LocalDate.now().toString()))
                .andExpect(redirectedUrl(base))
                .andExpect(flash().attributeExists("mensaje"));
        mockMvc.perform(post(base + "/cosecha").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR"))
                        .param("kgCosechados", "400"))
                .andExpect(redirectedUrl(base));
        mockMvc.perform(post(base + "/ventas").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR"))
                        .param("kgVendidos", "400").param("precioPorKg", "1500")
                        .param("fecha", LocalDate.now().toString()))
                .andExpect(redirectedUrl(base));

        mockMvc.perform(get(base).with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/costos/detalle"))
                .andExpect(model().attributeExists("indicadores", "costos", "ventas", "desgloseCostos"))
                .andExpect(content().string(containsString("Cosecha diciembre")))
                .andExpect(content().string(containsString("Fumigadora")));

        mockMvc.perform(get("/productor/costos").with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cosecha diciembre")));

        mockMvc.perform(post(base + "/cerrar").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(redirectedUrl(base));
        mockMvc.perform(get(base).with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isOk());
    }

    @Test
    void erroresDeValidacionVuelvenAlDetalleYCicloAjenoDaError() throws Exception {
        Producto producto = prepararProductor();
        CicloForm form = new CicloForm();
        form.setProductoId(producto.getId());
        form.setNombre("Ciclo validación");
        CicloProduccion ciclo = costosService.crearCiclo(PRODUCTOR, form);
        String base = "/productor/costos/" + ciclo.getId();

        mockMvc.perform(post(base + "/costos").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR"))
                        .param("tipo", "GASTO").param("descripcion", "").param("monto", "-1"))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/costos/detalle"))
                .andExpect(model().attributeHasFieldErrors("costoForm", "monto", "descripcion", "categoria"));

        mockMvc.perform(post(base + "/ventas").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR"))
                        .param("kgVendidos", "0").param("precioPorKg", ""))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("ventaForm", "kgVendidos", "precioPorKg"));

        mockMvc.perform(post("/productor/costos").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR"))
                        .param("nombre", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/costos/ciclo-form"));

        registrar("otro.prod@agromarket.test");
        mockMvc.perform(get(base).with(user("otro.prod@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(base + "/cerrar").with(csrf()).with(user("otro.prod@agromarket.test").roles("PRODUCTOR")))
                .andExpect(redirectedUrl(base))
                .andExpect(flash().attribute("errorCostos", "Ciclo no encontrado o sin permisos."));
        assertFalse(costosService.obtenerCiclo(ciclo.getId(), PRODUCTOR).isCerrado());
    }

    private void registrar(String correo) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Costos Web");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);
    }

    private Producto prepararProductor() {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Costos Web");
        reg.setCorreo(PRODUCTOR);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        ProductoForm form = new ProductoForm();
        form.setNombre("Mora de castilla");
        form.setDescripcion("Mora fresca de clima frío.");
        form.setCategoriaId(categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0).getId());
        form.setPrecio(new BigDecimal("4800"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(100);
        form.setDepartamento("Santander");
        form.setMunicipio("Piedecuesta");
        return productoService.crear(PRODUCTOR, form, List.of());
    }
}
