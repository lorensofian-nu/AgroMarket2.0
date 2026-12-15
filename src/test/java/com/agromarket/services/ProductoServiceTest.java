package com.agromarket.services;

import com.agromarket.dto.CicloForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.ProductoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ProductoServiceTest {

    @Autowired
    private ProductoService productoService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private CloudinaryService cloudinaryService;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CostosProduccionService costosProduccionService;

    @Test
    void creaProductoEnEstadoPendienteYModera() {
        registrarProductor("prod1@agromarket.test");
        Categoria categoria = obtenerCategoria();

        ProductoForm form = crearProductoForm(categoria.getId(), new BigDecimal("4500.00"), 50);
        Producto creado = productoService.crear("prod1@agromarket.test", form, List.of());

        assertNotNull(creado.getId());
        assertEquals(EstadoProducto.PENDIENTE_APROBACION, creado.getEstado());

        Producto aprobado = productoService.aprobar(creado.getId());
        assertEquals(EstadoProducto.DISPONIBLE, aprobado.getEstado());
        assertNull(aprobado.getMotivoRechazo());

        Producto agotado = productoService.marcarAgotado(creado.getId(), "prod1@agromarket.test");
        assertEquals(EstadoProducto.AGOTADO, agotado.getEstado());
        assertEquals(0, agotado.getCantidadDisponible());

        Producto inactivo = productoService.desactivar(creado.getId(), "prod1@agromarket.test");
        assertEquals(EstadoProducto.INACTIVO, inactivo.getEstado());
    }

    @Test
    void impideEditarProductoDeOtroProductor() {
        registrarProductor("dueno@agromarket.test");
        registrarProductor("ajeno@agromarket.test");
        Categoria categoria = obtenerCategoria();

        Producto creado = productoService.crear(
                "dueno@agromarket.test",
                crearProductoForm(categoria.getId(), new BigDecimal("3000.00"), 20),
                List.of());

        ProductoForm edicion = crearProductoForm(categoria.getId(), new BigDecimal("3200.00"), 15);
        assertThrows(IllegalArgumentException.class,
                () -> productoService.actualizar(creado.getId(), "ajeno@agromarket.test", edicion, List.of()));
    }

    @Test
    void rechazaPrecioCeroOCantidadNegativa() {
        registrarProductor("valprod@agromarket.test");
        Categoria categoria = obtenerCategoria();

        ProductoForm precioInvalido = crearProductoForm(categoria.getId(), BigDecimal.ZERO, 10);
        assertThrows(IllegalArgumentException.class,
                () -> productoService.crear("valprod@agromarket.test", precioInvalido, List.of()));

        ProductoForm stockNegativo = crearProductoForm(categoria.getId(), new BigDecimal("1000"), -1);
        assertThrows(IllegalArgumentException.class,
                () -> productoService.crear("valprod@agromarket.test", stockNegativo, List.of()));
    }

    @Test
    void rechazaPublicacionConMotivoYValidaImagenes() {
        registrarProductor("modprod@agromarket.test");
        Categoria categoria = obtenerCategoria();

        Producto creado = productoService.crear(
                "modprod@agromarket.test",
                crearProductoForm(categoria.getId(), new BigDecimal("2500"), 12),
                List.of());

        Producto rechazado = productoService.rechazar(creado.getId(), "Descripción incompleta.");
        assertEquals(EstadoProducto.RECHAZADO, rechazado.getEstado());
        assertEquals("Descripción incompleta.", rechazado.getMotivoRechazo());

        MockMultipartFile pdfInvalido = new MockMultipartFile(
                "imagenes", "doc.pdf", "application/pdf", new byte[]{1, 2, 3});
        assertThrows(IllegalArgumentException.class, () -> cloudinaryService.validarArchivo(pdfInvalido));
    }

    @Test
    void eliminaProductoPropioConSusMovimientos() {
        registrarProductor("borrar@agromarket.test");
        Categoria categoria = obtenerCategoria();

        Producto creado = productoService.crear(
                "borrar@agromarket.test",
                crearProductoForm(categoria.getId(), new BigDecimal("3000.00"), 20),
                List.of());
        Long id = creado.getId();

        productoService.eliminar(id, "borrar@agromarket.test");

        assertTrue(productoRepository.findById(id).isEmpty());
    }

    @Test
    void noEliminaProductoDeOtroProductor() {
        registrarProductor("dueno2@agromarket.test");
        registrarProductor("ajeno2@agromarket.test");
        Categoria categoria = obtenerCategoria();

        Producto creado = productoService.crear(
                "dueno2@agromarket.test",
                crearProductoForm(categoria.getId(), new BigDecimal("3000.00"), 20),
                List.of());

        assertThrows(IllegalArgumentException.class,
                () -> productoService.eliminar(creado.getId(), "ajeno2@agromarket.test"));
        assertTrue(productoRepository.findById(creado.getId()).isPresent());
    }

    @Test
    void noEliminaProductoConCiclosDeProduccion() {
        registrarProductor("con_ciclo@agromarket.test");
        Categoria categoria = obtenerCategoria();

        Producto creado = productoService.crear(
                "con_ciclo@agromarket.test",
                crearProductoForm(categoria.getId(), new BigDecimal("3000.00"), 20),
                List.of());

        CicloForm cicloForm = new CicloForm();
        cicloForm.setProductoId(creado.getId());
        cicloForm.setNombre("Ciclo 1");
        cicloForm.setFechaInicio(LocalDate.now().minusDays(5));
        costosProduccionService.crearCiclo("con_ciclo@agromarket.test", cicloForm);

        assertThrows(IllegalArgumentException.class,
                () -> productoService.eliminar(creado.getId(), "con_ciclo@agromarket.test"));
        assertTrue(productoRepository.findById(creado.getId()).isPresent());
    }

    private void registrarProductor(String correo) {
        RegistroForm form = new RegistroForm();
        form.setNombre("Productor Test");
        form.setCorreo(correo);
        form.setPassword("clave123");
        form.setConfirmarPassword("clave123");
        form.setRolComprador(false);
        form.setRolProductor(true);
        usuarioService.registrar(form);
    }

    private Categoria obtenerCategoria() {
        return categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
    }

    private ProductoForm crearProductoForm(Long categoriaId, BigDecimal precio, int cantidad) {
        ProductoForm form = new ProductoForm();
        form.setNombre("Papa criolla fresca");
        form.setDescripcion("Cosecha seleccionada de primera calidad.");
        form.setCategoriaId(categoriaId);
        form.setPrecio(precio);
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(cantidad);
        form.setDepartamento("Boyacá");
        form.setMunicipio("Tunja");
        return form;
    }
}
