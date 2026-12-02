package com.agromarket.controllers;

import com.agromarket.dto.ChatRespuestaDTO;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.services.AsistenteChatService;
import com.agromarket.services.ProductoService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AsistenteChatTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AsistenteChatService asistenteChatService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void recomiendaProductosPorCriteriosYRespondeConsultas() {
        registrarProductor("bot_prod@agromarket.test");
        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);

        ProductoForm barato = new ProductoForm();
        barato.setNombre("Mango dulce");
        barato.setDescripcion("Mango fresco de cosecha.");
        barato.setCategoriaId(cat.getId());
        barato.setPrecio(new BigDecimal("2500"));
        barato.setUnidadVenta("kg");
        barato.setCantidadDisponible(100);
        barato.setDepartamento("Tolima");
        barato.setMunicipio("Espinal");
        productoService.aprobar(productoService.crear("bot_prod@agromarket.test", barato, List.of()).getId());

        ChatRespuestaDTO porPrecio = asistenteChatService.responder("Recomiéndame productos en Tolima por menos de 3000");
        assertFalse(porPrecio.productos().isEmpty());
        assertTrue(porPrecio.productos().stream().anyMatch(p -> p.nombre().equals("Mango dulce")));

        ChatRespuestaDTO faq = asistenteChatService.responder("¿Cómo envío una solicitud para comprar?");
        assertTrue(faq.respuesta().contains("solicitud comercial"));
    }

    @Test
    void endpointRestRespondeConCsrfYValidaMensajeVacio() throws Exception {
        mockMvc.perform(post("/api/asistente/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mensaje\":\"¿Cómo puedo publicar un producto?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proveedor").value("local"))
                .andExpect(content().string(containsString("Productor")));

        mockMvc.perform(post("/api/asistente/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mensaje\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    private void registrarProductor(String correo) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Bot");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);
    }
}
