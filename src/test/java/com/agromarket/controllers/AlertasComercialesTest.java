package com.agromarket.controllers;

import com.agromarket.dto.BusquedaCompraForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.dto.SolicitudForm;
import com.agromarket.entities.Alerta;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.TipoAlerta;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.services.AlertaService;
import com.agromarket.services.BusquedaCompraService;
import com.agromarket.services.ProductoService;
import com.agromarket.services.SolicitudService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
class AlertasComercialesTest {

    private static final String PRODUCTOR = "prod.alertas@agromarket.test";
    private static final String OTRO_PRODUCTOR = "otro.alertas@agromarket.test";
    private static final String COMPRADOR = "comp.alertas@agromarket.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private SolicitudService solicitudService;

    @Autowired
    private BusquedaCompraService busquedaService;

    @Autowired
    private AlertaService alertaService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    private Producto producto;
    private Producto productoSecundario;

    @BeforeEach
    void prepararUsuariosYProductos() {
        registrar(PRODUCTOR, false, true);
        registrar(OTRO_PRODUCTOR, false, true);
        registrar(COMPRADOR, true, false);
        producto = publicar(PRODUCTOR, "Uchuva dorada", "Boyacá");
        productoSecundario = publicar(PRODUCTOR, "Uchuva orgánica", "Boyacá");
        publicar(OTRO_PRODUCTOR, "Uchuva de exportación", "Antioquia");
    }

    @Test
    void elFlujoDeUnaSolicitudAvisaACadaParte() {
        Solicitud solicitud = solicitar();
        assertEquals(TipoAlerta.COMPRADOR_INTERESADO, unicaAlerta(PRODUCTOR).getTipo());
        assertEquals(0, alertaService.contarSinLeer(OTRO_PRODUCTOR));

        solicitudService.responder(solicitud.getId(), PRODUCTOR, EstadoSolicitud.ACEPTADA, null);
        Alerta respuesta = unicaAlerta(COMPRADOR);
        assertEquals(TipoAlerta.SOLICITUD_RESPONDIDA, respuesta.getTipo());
        assertTrue(respuesta.getMensaje().contains("aceptó"));

        Solicitud cancelada = solicitar();
        solicitudService.cancelar(cancelada.getId(), COMPRADOR);
        assertEquals(TipoAlerta.SOLICITUD_CANCELADA, alertaService.listar(PRODUCTOR).getFirst().getTipo());
    }

    @Test
    void unaBusquedaAvisaUnaVezACadaProductorCompatible() {
        assertEquals(2, busquedaService.publicar(COMPRADOR, buscar("uchuvas", null)).getProductoresAvisados());
        assertEquals(TipoAlerta.OPORTUNIDAD_VENTA, unicaAlerta(PRODUCTOR).getTipo());
        assertEquals(TipoAlerta.OPORTUNIDAD_VENTA, unicaAlerta(OTRO_PRODUCTOR).getTipo());

        assertThrows(IllegalArgumentException.class,
                () -> busquedaService.publicar(COMPRADOR, buscar("Uchuvas", null)));
    }

    @Test
    void laBusquedaRespetaElDepartamento() {
        assertEquals(1, busquedaService.publicar(COMPRADOR, buscar("uchuva", "boyaca")).getProductoresAvisados());
        assertEquals(0, alertaService.contarSinLeer(OTRO_PRODUCTOR));
    }

    @Test
    void nadiePuedeAbrirAlertasAjenas() throws Exception {
        solicitar();
        Long id = unicaAlerta(PRODUCTOR).getId();

        mockMvc.perform(post("/alertas/{id}/abrir", id).with(csrf()).with(user(OTRO_PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isBadRequest());
        assertEquals(1, alertaService.contarSinLeer(PRODUCTOR));

        mockMvc.perform(post("/alertas/{id}/abrir", id).with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(redirectedUrl("/productor/solicitudes"));
        assertEquals(0, alertaService.contarSinLeer(PRODUCTOR));
    }

    @Test
    void muestraElContadorYPermiteLeerTodas() throws Exception {
        solicitar();
        solicitar(productoSecundario);

        mockMvc.perform(get("/alertas").with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("badge-danger\">2</span>")))
                .andExpect(content().string(containsString("Uchuva dorada")));

        mockMvc.perform(post("/alertas/leer-todas").with(csrf()).with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(redirectedUrl("/alertas"));
        assertEquals(0, alertaService.contarSinLeer(PRODUCTOR));
    }

    @Test
    void soloLosCompradoresPublicanBusquedas() throws Exception {
        mockMvc.perform(get("/comprador/busquedas").with(user(PRODUCTOR).roles("PRODUCTOR")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/comprador/busquedas").with(csrf()).with(user(COMPRADOR).roles("COMPRADOR"))
                        .param("producto", "").param("cantidad", "0").param("unidad", "kg"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escribe el producto que buscas.")));

        mockMvc.perform(post("/comprador/busquedas").with(csrf()).with(user(COMPRADOR).roles("COMPRADOR"))
                        .param("producto", "uchuva").param("cantidad", "30").param("unidad", "kg"))
                .andExpect(redirectedUrl("/comprador/busquedas"));
        assertEquals(1, alertaService.contarSinLeer(PRODUCTOR));
    }

    private Alerta unicaAlerta(String correo) {
        List<Alerta> alertas = alertaService.listar(correo);
        assertEquals(1, alertas.size());
        return alertas.getFirst();
    }

    private Solicitud solicitar() {
        return solicitar(producto);
    }

    private Solicitud solicitar(Producto productoSolicitado) {
        SolicitudForm form = new SolicitudForm();
        form.setProductoId(productoSolicitado.getId());
        form.setCantidadSolicitada(5);
        return solicitudService.crear(COMPRADOR, form);
    }

    private BusquedaCompraForm buscar(String nombre, String departamento) {
        BusquedaCompraForm form = new BusquedaCompraForm();
        form.setProducto(nombre);
        form.setCantidad(30);
        form.setDepartamento(departamento);
        return form;
    }

    private void registrar(String correo, boolean comprador, boolean productor) {
        RegistroForm form = new RegistroForm();
        form.setNombre("Usuario Alertas");
        form.setCorreo(correo);
        form.setPassword("clave123");
        form.setConfirmarPassword("clave123");
        form.setRolComprador(comprador);
        form.setRolProductor(productor);
        usuarioService.registrar(form);
    }

    private Producto publicar(String correo, String nombre, String departamento) {
        ProductoForm form = new ProductoForm();
        form.setNombre(nombre);
        form.setDescripcion("Fruta fresca de cosecha reciente.");
        form.setCategoriaId(categoriaRepository.findByActivaTrueOrderByNombreAsc().getFirst().getId());
        form.setPrecio(new BigDecimal("5000"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(50);
        form.setDepartamento(departamento);
        form.setMunicipio("Centro");
        return productoService.aprobar(productoService.crear(correo, form, List.of()).getId());
    }
}
