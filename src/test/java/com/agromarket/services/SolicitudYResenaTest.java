package com.agromarket.services;

import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.dto.ResenaForm;
import com.agromarket.dto.SolicitudForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Resena;
import com.agromarket.entities.Solicitud;
import com.agromarket.repositories.CategoriaRepository;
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
    private CategoriaRepository categoriaRepository;

    @Test
    void flujoCompletoDeSolicitudSinReservarInventario() {
        registrar("prod@agromarket.test", false, true);
        registrar("otro@agromarket.test", false, true);
        registrar("comp@agromarket.test", true, false);
        Producto producto = crearProductoDisponible("prod@agromarket.test", 40);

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
    }

    @Test
    void publicaResenaBasicaYEvitaDuplicados() {
        registrar("prod2@agromarket.test", false, true);
        registrar("comp2@agromarket.test", true, false);
        Producto producto = crearProductoDisponible("prod2@agromarket.test", 25);

        ResenaForm form = new ResenaForm();
        form.setProductoId(producto.getId());
        form.setCalificacion(5);
        form.setComentario("Excelente calidad y frescura.");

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
