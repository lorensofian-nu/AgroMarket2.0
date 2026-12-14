package com.agromarket.services;

import com.agromarket.dto.MovimientoInventarioForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.dto.ResumenInventarioDTO;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.MovimientoInventario;
import com.agromarket.entities.Producto;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.repositories.CategoriaRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class InventarioServiceTest {

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void registraStockInicialYMovimientosEntradaSalidaYAjuste() {
        registrarProductor("inv1@agromarket.test");
        Producto producto = crearProducto("inv1@agromarket.test", "Café pergamino", 20, 5);
        productoService.aprobar(producto.getId());

        List<MovimientoInventario> iniciales = inventarioService.listarMovimientos(
                "inv1@agromarket.test", producto.getId(), null);
        assertEquals(1, iniciales.size());
        assertEquals(TipoMovimientoInventario.ENTRADA, iniciales.get(0).getTipo());
        assertEquals(20, iniciales.get(0).getStockResultante());

        inventarioService.registrarMovimiento(
                "inv1@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.ENTRADA, 15, "Nueva cosecha"));
        assertEquals(35, productoService.buscarPropio(producto.getId(), "inv1@agromarket.test").getCantidadDisponible());

        inventarioService.registrarMovimiento(
                "inv1@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.SALIDA, 30, "Venta directa"));
        Producto stockBajo = productoService.buscarPropio(producto.getId(), "inv1@agromarket.test");
        assertEquals(5, stockBajo.getCantidadDisponible());
        assertTrue(stockBajo.isStockBajo());
        assertEquals(EstadoProducto.DISPONIBLE, stockBajo.getEstado());

        inventarioService.registrarMovimiento(
                "inv1@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.SALIDA, 5, "Última entrega"));
        Producto agotado = productoService.buscarPropio(producto.getId(), "inv1@agromarket.test");
        assertEquals(0, agotado.getCantidadDisponible());
        assertEquals(EstadoProducto.AGOTADO, agotado.getEstado());

        inventarioService.registrarMovimiento(
                "inv1@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.ENTRADA, 10, "Reposición"));
        Producto repuesto = productoService.buscarPropio(producto.getId(), "inv1@agromarket.test");
        assertEquals(10, repuesto.getCantidadDisponible());
        assertEquals(EstadoProducto.DISPONIBLE, repuesto.getEstado());
        assertFalse(repuesto.isStockBajo());

        MovimientoInventario ajuste = inventarioService.registrarMovimiento(
                "inv1@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.AJUSTE, 18, "Conteo físico"));
        assertEquals(10, ajuste.getStockAnterior());
        assertEquals(18, ajuste.getStockResultante());
        assertEquals(8, ajuste.getCantidad());

        List<Producto> productos = inventarioService.listarProductosProductor("inv1@agromarket.test");
        ResumenInventarioDTO resumen = inventarioService.obtenerResumen("inv1@agromarket.test", productos);
        assertEquals(1, resumen.totalProductos());
        assertEquals(18, resumen.unidadesTotales());
        assertEquals(3, resumen.totalEntradas());
        assertEquals(2, resumen.totalSalidas());
    }

    @Test
    void impideSalidaMayorAlStockYAjusteSinCambio() {
        registrarProductor("inv2@agromarket.test");
        Producto producto = crearProducto("inv2@agromarket.test", "Yuca llanera", 12, 3);

        assertThrows(IllegalArgumentException.class, () -> inventarioService.registrarMovimiento(
                "inv2@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.SALIDA, 13, "Salida imposible")));

        assertThrows(IllegalArgumentException.class, () -> inventarioService.registrarMovimiento(
                "inv2@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.AJUSTE, 12, "Sin diferencia")));
    }

    @Test
    void impideModificarInventarioDeOtroProductorYMantieneModeracion() {
        registrarProductor("duenoinv@agromarket.test");
        registrarProductor("ajenoinv@agromarket.test");
        Producto producto = crearProducto("duenoinv@agromarket.test", "Plátano hartón", 10, 4);

        assertThrows(IllegalArgumentException.class, () -> inventarioService.registrarMovimiento(
                "ajenoinv@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.ENTRADA, 5, "Intento ajeno")));

        assertThrows(IllegalArgumentException.class, () ->
                inventarioService.actualizarStockMinimo(producto.getId(), "ajenoinv@agromarket.test", 2));

        inventarioService.registrarMovimiento(
                "duenoinv@agromarket.test",
                crearForm(producto.getId(), TipoMovimientoInventario.ENTRADA, 5, "Cosecha adicional"));
        Producto actualizado = productoService.buscarPropio(producto.getId(), "duenoinv@agromarket.test");
        assertEquals(15, actualizado.getCantidadDisponible());
        assertEquals(EstadoProducto.PENDIENTE_APROBACION, actualizado.getEstado());
    }

    private MovimientoInventarioForm crearForm(
            Long productoId,
            TipoMovimientoInventario tipo,
            int cantidad,
            String motivo) {
        MovimientoInventarioForm form = new MovimientoInventarioForm();
        form.setProductoId(productoId);
        form.setTipo(tipo);
        form.setCantidad(cantidad);
        form.setMotivo(motivo);
        return form;
    }

    private void registrarProductor(String correo) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Inventario");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);
    }

    private Producto crearProducto(String correo, String nombre, int stock, int stockMinimo) {
        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm form = new ProductoForm();
        form.setNombre(nombre);
        form.setDescripcion("Producto agrícola de prueba.");
        form.setCategoriaId(cat.getId());
        form.setPrecio(new BigDecimal("4200"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(stock);
        form.setStockMinimo(stockMinimo);
        form.setDepartamento("Antioquia");
        form.setMunicipio("Rionegro");
        return productoService.crear(correo, form, List.of());
    }
}
