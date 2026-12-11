package com.agromarket.services;

import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.dto.ResenaForm;
import com.agromarket.dto.SolicitudForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Resena;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class SolicitudYResenaTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private SolicitudService solicitudService;

    @Autowired
    private ResenaService resenaService;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Test
    void flujoCompletoDeSolicitudDescuentaStockYMarcaAgotado() {
        registrar("prod@agromarket.test", false, true);
        registrar("otro@agromarket.test", false, true);
        registrar("comp@agromarket.test", true, false);
        Producto producto = crearProductoDisponible("prod@agromarket.test", 40);

        SolicitudForm excesoForm = new SolicitudForm();
        excesoForm.setProductoId(producto.getId());
        excesoForm.setCantidadSolicitada(50);
        assertThrows(IllegalArgumentException.class,
                () -> solicitudService.crear("comp@agromarket.test", excesoForm));

        SolicitudForm form = new SolicitudForm();
        form.setProductoId(producto.getId());
        form.setCantidadSolicitada(15);
        form.setMensaje("¿Tienen envío a Bogotá?");

        Solicitud creada = solicitudService.crear("comp@agromarket.test", form);
        assertNotNull(creada.getId());
        assertEquals(EstadoSolicitud.PENDIENTE, creada.getEstado());
        assertEquals("kg", creada.getUnidad());
        assertEquals(40, productoService.buscarDetallePublico(producto.getId()).getCantidadDisponible());

        assertThrows(IllegalArgumentException.class,
                () -> solicitudService.responder(creada.getId(), "otro@agromarket.test", EstadoSolicitud.ACEPTADA, "No soy dueño"));

        Solicitud aceptada = solicitudService.responder(
                creada.getId(), "prod@agromarket.test", EstadoSolicitud.ACEPTADA, "Sí, despachamos los martes.");
        assertEquals(EstadoSolicitud.ACEPTADA, aceptada.getEstado());
        assertEquals("Sí, despachamos los martes.", aceptada.getRespuestaProductor());
        assertEquals(25, productoService.buscarDetallePublico(producto.getId()).getCantidadDisponible());
        assertEquals(1, inventarioService.listarMovimientos(
                "prod@agromarket.test", producto.getId(), TipoMovimientoInventario.SALIDA).size());

        // No se puede volver a responder una solicitud que ya no está PENDIENTE
        assertThrows(IllegalArgumentException.class,
                () -> solicitudService.responder(creada.getId(), "prod@agromarket.test", EstadoSolicitud.RECHAZADA, "Cambio de opinión"));

        // Al aceptar el resto del stock, el producto pasa a AGOTADO
        SolicitudForm restoForm = new SolicitudForm();
        restoForm.setProductoId(producto.getId());
        restoForm.setCantidadSolicitada(25);
        Solicitud segunda = solicitudService.crear("comp@agromarket.test", restoForm);
        solicitudService.responder(segunda.getId(), "prod@agromarket.test", EstadoSolicitud.ACEPTADA, "Último lote");

        Producto agotado = productoRepository.findById(producto.getId()).orElseThrow();
        assertEquals(0, agotado.getCantidadDisponible());
        assertEquals(EstadoProducto.AGOTADO, agotado.getEstado());
    }

    @Test
    void aceptaUnidadesDeVentaYDescuentaSuPesoSinPerderElSobrante() {
        String correoProductor = "banano@agromarket.test";
        String correoComprador = "cliente.peso@agromarket.test";
        registrar(correoProductor, false, true);
        registrar(correoComprador, true, false);
        Producto producto = crearProductoDisponible(correoProductor, 10);
        ProductoForm publicacion = productoService.cargarFormulario(producto);
        publicacion.setUnidadVenta("libra");
        publicacion.setPesoUnidadVentaGramos(500);
        publicacion.setStockFisicoKg(new BigDecimal("10.250"));
        productoService.actualizar(producto.getId(), correoProductor, publicacion, List.of());

        SolicitudForm pedido = new SolicitudForm();
        pedido.setProductoId(producto.getId());
        pedido.setCantidadSolicitada(3);
        Solicitud primera = solicitudService.crear(correoComprador, pedido);
        assertEquals(10250L, productoService.buscarDetallePublico(producto.getId()).getStockFisicoGramos());
        solicitudService.responder(primera.getId(), correoProductor, EstadoSolicitud.ACEPTADA, null);

        Producto restante = productoService.buscarDetallePublico(producto.getId());
        assertEquals(17, restante.getCantidadDisponible());
        assertEquals(8750L, restante.getStockFisicoGramos());

        pedido.setCantidadSolicitada(18);
        assertThrows(IllegalArgumentException.class,
                () -> solicitudService.crear(correoComprador, pedido));
    }

    @Test
    void publicaResenaSoloConSolicitudAceptadaYEvitaDuplicados() {
        registrar("prod2@agromarket.test", false, true);
        registrar("comp2@agromarket.test", true, false);
        Producto producto = crearProductoDisponible("prod2@agromarket.test", 25);

        ResenaForm form = new ResenaForm();
        form.setProductoId(producto.getId());
        form.setCalificacion(5);
        form.setComentario("Excelente calidad y frescura.");

        // Sin solicitud aceptada no puede reseñar
        assertThrows(IllegalArgumentException.class, () -> resenaService.crear("comp2@agromarket.test", form));

        SolicitudForm solForm = new SolicitudForm();
        solForm.setProductoId(producto.getId());
        solForm.setCantidadSolicitada(2);
        Solicitud sol = solicitudService.crear("comp2@agromarket.test", solForm);
        solicitudService.responder(sol.getId(), "prod2@agromarket.test", EstadoSolicitud.ACEPTADA, "Listo");

        Resena resena = resenaService.crear("comp2@agromarket.test", form);
        assertNotNull(resena.getId());
        assertEquals(1, resenaService.listarPorProducto(producto.getId()).size());

        assertThrows(IllegalArgumentException.class, () -> resenaService.crear("comp2@agromarket.test", form));
    }

    private void registrar(String correo, boolean comprador, boolean productor) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Usuario Test");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(comprador);
        reg.setRolProductor(productor);
        usuarioService.registrar(reg);
    }

    private Producto crearProductoDisponible(String correoProductor, int stock) {
        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm form = new ProductoForm();
        form.setNombre("Tomate chonto");
        form.setDescripcion("Tomate fresco de invernadero.");
        form.setCategoriaId(cat.getId());
        form.setPrecio(new BigDecimal("3200"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(stock);
        form.setDepartamento("Cundinamarca");
        form.setMunicipio("Fusagasugá");
        Producto creado = productoService.crear(correoProductor, form, List.of());
        return productoService.aprobar(creado.getId());
    }
}
