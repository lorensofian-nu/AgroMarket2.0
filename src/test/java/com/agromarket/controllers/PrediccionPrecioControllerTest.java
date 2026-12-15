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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
}
