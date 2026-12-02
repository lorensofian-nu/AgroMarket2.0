package com.agromarket.controllers;

import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Solicitud;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.services.ProductoService;
import com.agromarket.services.SolicitudService;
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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SolicitudYResenaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private SolicitudService solicitudService;

    @Test
    @WithMockUser(username = "solo_prod@agromarket.test", roles = "PRODUCTOR")
    void productorNoPuedeAccederARutasExclusivasDeComprador() throws Exception {
        mockMvc.perform(get("/comprador/solicitudes")).andExpect(status().isForbidden());
    }

    @Test
    void compradorEnviaSolicitudYPublicaResenaYProductorConsulta() throws Exception {
        registrar("prod_web@agromarket.test", false, true);
        registrar("comp_web@agromarket.test", true, false);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm pForm = new ProductoForm();
        pForm.setNombre("Mora de Castilla");
        pForm.setDescripcion("Mora fresca seleccionada.");
        pForm.setCategoriaId(cat.getId());
        pForm.setPrecio(new BigDecimal("5000"));
        pForm.setUnidadVenta("kg");
        pForm.setCantidadDisponible(20);
        pForm.setDepartamento("Santander");
        pForm.setMunicipio("Piedecuesta");
        Producto producto = productoService.aprobar(
                productoService.crear("prod_web@agromarket.test", pForm, List.of()).getId());

        mockMvc.perform(post("/comprador/solicitudes")
                        .with(csrf())
                        .with(user("comp_web@agromarket.test").roles("COMPRADOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("cantidadSolicitada", "5")
                        .param("mensaje", "Necesito entrega semanal"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/comprador/solicitudes?enviada"));

        mockMvc.perform(get("/comprador/solicitudes")
                        .with(user("comp_web@agromarket.test").roles("COMPRADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mora de Castilla")));

        mockMvc.perform(get("/productor/solicitudes")
                        .with(user("prod_web@agromarket.test").roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Necesito entrega semanal")));

        Solicitud sol = solicitudService.listarPorProductor("prod_web@agromarket.test").get(0);
        solicitudService.responder(sol.getId(), "prod_web@agromarket.test", EstadoSolicitud.ACEPTADA, "Aceptada");

        mockMvc.perform(post("/comprador/resenas")
                        .with(csrf())
                        .with(user("comp_web@agromarket.test").roles("COMPRADOR"))
                        .param("productoId", String.valueOf(producto.getId()))
                        .param("calificacion", "5")
                        .param("comentario", "Muy buen producto"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalogo/" + producto.getId()));
    }

    private void registrar(String correo, boolean comprador, boolean productor) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Usuario Web");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(comprador);
        reg.setRolProductor(productor);
        usuarioService.registrar(reg);
    }
}
