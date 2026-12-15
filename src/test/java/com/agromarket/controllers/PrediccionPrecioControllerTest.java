package com.agromarket.controllers;

import com.agromarket.dto.HistorialPrecioForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.services.HistorialPrecioService;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PrediccionPrecioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private HistorialPrecioService historialPrecioService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void anonimoEsRedirigidoALogin() throws Exception {
        mockMvc.perform(get("/predicciones"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(username = "comp@agromarket.test", roles = "COMPRADOR")
    void compradorNoPuedeVerPredicciones() throws Exception {
        mockMvc.perform(get("/predicciones"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@agromarket.test", roles = "ADMINISTRADOR")
    void administradorNoPuedeVerPredicciones() throws Exception {
        mockMvc.perform(get("/predicciones"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "vend@agromarket.test", roles = "PRODUCTOR")
    void vistaPrincipalYConsultasDelVendedorRespondenOk() throws Exception {
        mockMvc.perform(get("/predicciones"))
                .andExpect(status().isOk())
                .andExpect(view().name("prediccion/index"));

        mockMvc.perform(get("/predicciones/productos"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/predicciones/historial"))
                .andExpect(status().isOk())
                .andExpect(view().name("prediccion/index"));
    }

    @Test
    @WithMockUser(username = "comp@agromarket.test", roles = "COMPRADOR")
    void compradorNoPuedeRegistrarHistorialDePrecios() throws Exception {
        mockMvc.perform(post("/predicciones/historial")
                        .with(csrf())
                        .param("productoId", "1")
                        .param("precio", "5000")
                        .param("unidadMedida", "kg")
                        .param("region", "Boyacá")
                        .param("fechaPrecio", LocalDate.now().toString())
                        .param("fuente", "SIPSA"))
                .andExpect(status().isForbidden());
    }

    @Test
    void productorRegistraHistorialYUsuarioGeneraPrediccion() throws Exception {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Web");
        reg.setCorreo("prod_pred@agromarket.test");
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm pForm = new ProductoForm();
        pForm.setNombre("Aguacate Predicción");
        pForm.setDescripcion("Aguacate de prueba.");
        pForm.setCategoriaId(cat.getId());
        pForm.setPrecio(new BigDecimal("6000"));
        pForm.setUnidadVenta("kg");
        pForm.setCantidadDisponible(80);
        pForm.setDepartamento("Antioquia");
        pForm.setMunicipio("Sonsón");
        Producto producto = productoService.aprobar(productoService.crear("prod_pred@agromarket.test", pForm, List.of()).getId());

        mockMvc.perform(post("/predicciones/historial")
                        .with(csrf())
                        .with(user("prod_pred@agromarket.test").roles("PRODUCTOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("precio", "5500")
                        .param("unidadMedida", "kg")
                        .param("region", "Antioquia")
                        .param("fechaPrecio", LocalDate.now().minusDays(20).toString())
                        .param("fuente", "SIPSA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/predicciones"));

        for (int i = 1; i <= 9; i++) {
            HistorialPrecioForm hForm = new HistorialPrecioForm();
            hForm.setProductoId(producto.getId());
            hForm.setPrecio(BigDecimal.valueOf(5500 + (i * 100L)));
            hForm.setUnidadMedida("kg");
            hForm.setRegion("Antioquia");
            hForm.setFechaPrecio(LocalDate.now().minusDays(20 - (i * 2L)));
            hForm.setFuente("SIPSA");
            historialPrecioService.registrar(hForm);
        }

        var resultadoGenerar = mockMvc.perform(post("/predicciones/generar")
                        .with(csrf())
                        .with(user("prod_pred@agromarket.test").roles("PRODUCTOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("region", "Antioquia")
                        .param("unidadMedida", "kg")
                        .param("horizonteDias", "15"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/predicciones/resultado/*"))
                .andReturn();

        // Seguir el redirect: la pagina de resultado debe renderizar sin errores (regresion del crash)
        mockMvc.perform(get(resultadoGenerar.getResponse().getRedirectedUrl())
                        .with(user("prod_pred@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("prediccion/resultado"))
                .andExpect(content().string(containsString("Aguacate Predicción")))
                .andExpect(content().string(containsString("PREDICCION_DATA")));
    }

    @Test
    void verSerieMuestraEstadisticasEnSeccionComparacion() throws Exception {
        registrarProductor("ver_serie@agromarket.test");
        Producto producto = crearProductoAprobado("ver_serie@agromarket.test", "Papa Serie");
        registrarHistorial(producto.getId(), "2000", LocalDate.now().minusDays(6));
        registrarHistorial(producto.getId(), "2100", LocalDate.now().minusDays(3));
        registrarHistorial(producto.getId(), "2200", LocalDate.now().minusDays(1));

        var resultado = mockMvc.perform(get("/predicciones/comparar")
                        .with(user("ver_serie@agromarket.test").roles("PRODUCTOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("region", "Boyacá")
                        .param("unidadMedida", "kg"))
                .andExpect(status().isOk())
                .andExpect(view().name("prediccion/index"))
                .andExpect(model().attributeExists("estadisticasComparacion"))
                .andExpect(content().string(containsString("id=\"comparacion\"")))
                .andExpect(content().string(containsString("Resumen de serie comparable")))
                .andExpect(content().string(containsString("Mínimo / Máximo")))
                .andReturn();

        String cuerpo = resultado.getResponse().getContentAsString();
        assertTrue(cuerpo.indexOf("id=\"comparacion\"") < cuerpo.indexOf("Calcular predicción a futuro"),
                "El resumen comparado debe quedar por encima del formulario de generar");
    }

    @Test
    void verResultadoAproximadoSinHistorialNoMuestraGraficaVacia() throws Exception {
        registrarProductor("ver_aproximada@agromarket.test");
        Producto producto = crearProductoAprobado("ver_aproximada@agromarket.test", "Queso Aproximado");

        var resultadoGenerar = mockMvc.perform(post("/predicciones/generar")
                        .with(csrf())
                        .with(user("ver_aproximada@agromarket.test").roles("PRODUCTOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("region", "Boyacá")
                        .param("unidadMedida", "kg")
                        .param("horizonteDias", "7"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/predicciones/resultado/*"))
                .andReturn();

        mockMvc.perform(get(resultadoGenerar.getResponse().getRedirectedUrl())
                        .with(user("ver_aproximada@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(view().name("prediccion/resultado"))
                .andExpect(content().string(containsString("Estimación aproximada")))
                .andExpect(content().string(containsString("No hay registros históricos comparables")))
                .andExpect(content().string(not(containsString("prediccionChart"))));
    }

    private void registrarProductor(String correo) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Predicción");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);
    }

    private Producto crearProductoAprobado(String correoProductor, String nombre) {
        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm form = new ProductoForm();
        form.setNombre(nombre);
        form.setDescripcion("Producto de prueba de predicciones.");
        form.setCategoriaId(cat.getId());
        form.setPrecio(new BigDecimal("3000"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(50);
        form.setDepartamento("Boyacá");
        form.setMunicipio("Tunja");
        return productoService.aprobar(productoService.crear(correoProductor, form, List.of()).getId());
    }

    private void registrarHistorial(Long productoId, String precio, LocalDate fecha) {
        HistorialPrecioForm form = new HistorialPrecioForm();
        form.setProductoId(productoId);
        form.setPrecio(new BigDecimal(precio));
        form.setUnidadMedida("kg");
        form.setRegion("Boyacá");
        form.setFechaPrecio(fecha);
        form.setFuente("SIPSA");
        historialPrecioService.registrar(form);
    }
}
