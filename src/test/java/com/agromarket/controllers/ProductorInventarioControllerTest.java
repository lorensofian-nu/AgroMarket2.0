package com.agromarket.controllers;

import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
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
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductorInventarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    @WithMockUser(username = "comprador@agromarket.test", roles = "COMPRADOR")
    void compradorNoPuedeAccederAInventarioProductor() throws Exception {
        mockMvc.perform(get("/productor/inventario"))
                .andExpect(status().isForbidden());
    }

    @Test
    void muestraBananoPorLibraYConservaPesoQueNoCompletaOtraUnidad() throws Exception {
        String correo = "peso.inv@agromarket.test";
        RegistroForm registro = new RegistroForm();
        registro.setNombre("Productor por peso");
        registro.setCorreo(correo);
        registro.setPassword("clave123");
        registro.setConfirmarPassword("clave123");
        registro.setRolComprador(false);
        registro.setRolProductor(true);
        usuarioService.registrar(registro);

        Categoria categoria = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        mockMvc.perform(multipart("/productor/productos")
                        .with(csrf()).with(user(correo).roles("PRODUCTOR"))
                        .param("nombre", "Banano por libra")
                        .param("descripcion", "Cosecha de banano fresco.")
                        .param("categoriaId", categoria.getId().toString())
                        .param("precio", "2500")
                        .param("unidadVenta", "libra")
                        .param("stockFisicoKg", "10")
                        .param("pesoUnidadVentaGramos", "500")
                        .param("departamento", "Norte de Santander")
                        .param("municipio", "Cúcuta"))
                .andExpect(redirectedUrl("/productor/productos?creado"));

        Producto producto = productoService.listarPorProductor(correo).getFirst();
        assertEquals(20, producto.getCantidadDisponible());
        mockMvc.perform(get("/productor/inventario").param("panel", "existencias")
                        .with(user(correo).roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("20 libra")))
                .andExpect(content().string(containsString("10 kg en inventario")));

        mockMvc.perform(post("/productor/inventario/movimientos")
                        .with(csrf()).with(user(correo).roles("PRODUCTOR"))
                        .param("productoId", producto.getId().toString())
                        .param("tipo", "ENTRADA")
                        .param("pesoKg", "0.25")
                        .param("motivo", "Ingreso de 250 gramos"))
                .andExpect(redirectedUrl("/productor/inventario?panel=historial"));

        Producto actualizado = productoService.buscarPropio(producto.getId(), correo);
        assertEquals(20, actualizado.getCantidadDisponible());
        assertEquals(10250L, actualizado.getStockFisicoGramos());
        mockMvc.perform(get("/productor/inventario").param("panel", "historial")
                        .with(user(correo).roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("0,25 kg")));
    }

    @Test
    void productorPuedeConsultarRegistrarMovimientosYActualizarStockMinimo() throws Exception {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Carlos Méndez");
        reg.setCorreo("carlos.inv@agromarket.test");
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm form = new ProductoForm();
        form.setNombre("Fresa fresca");
        form.setDescripcion("Fresa seleccionada de Sibaté.");
        form.setCategoriaId(cat.getId());
        form.setPrecio(new BigDecimal("5000"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(25);
        form.setDepartamento("Cundinamarca");
        form.setMunicipio("Sibaté");
        Producto producto = productoService.crear("carlos.inv@agromarket.test", form, List.of());

        mockMvc.perform(get("/productor/inventario")
                        .with(user("carlos.inv@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/inventario"))
                .andExpect(model().attribute("panelActivo", "resumen"))
                .andExpect(model().attributeExists("resumen", "productos", "movimientos", "alertasStock"));

        mockMvc.perform(get("/productor/inventario?panel=existencias")
                        .with(user("carlos.inv@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("panelActivo", "existencias"));

        mockMvc.perform(get("/productor/inventario?panel=movimiento")
                        .with(user("carlos.inv@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("panelActivo", "movimiento"));

        mockMvc.perform(get("/productor/inventario?panel=historial")
                        .with(user("carlos.inv@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("panelActivo", "historial"));

        mockMvc.perform(post("/productor/inventario/movimientos")
                        .with(csrf())
                        .with(user("carlos.inv@agromarket.test").roles("PRODUCTOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("tipo", "ENTRADA")
                        .param("cantidad", "15")
                        .param("motivo", "Recolección de mañana"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/productor/inventario?panel=historial"));

        assertEquals(40, productoService.buscarPropio(producto.getId(), "carlos.inv@agromarket.test").getCantidadDisponible());

        mockMvc.perform(post("/productor/inventario/movimientos")
                        .with(csrf())
                        .with(user("carlos.inv@agromarket.test").roles("PRODUCTOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("tipo", "SALIDA")
                        .param("cantidad", "100")
                        .param("motivo", "Salida excesiva"))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/inventario"))
                .andExpect(model().attribute("panelActivo", "movimiento"))
                .andExpect(model().attributeExists("errorMovimiento"));

        mockMvc.perform(post("/productor/inventario/" + producto.getId() + "/stock-minimo")
                        .with(csrf())
                        .with(user("carlos.inv@agromarket.test").roles("PRODUCTOR"))
                        .param("stockMinimo", "8"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/productor/inventario?panel=existencias"));

        assertEquals(8, productoService.buscarPropio(producto.getId(), "carlos.inv@agromarket.test").getStockMinimoEfectivo());
    }
}
