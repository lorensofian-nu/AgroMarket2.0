package com.agromarket.services;

import com.agromarket.dto.EstadisticasHistorialDTO;
import com.agromarket.dto.HistorialPrecioForm;
import com.agromarket.dto.PrediccionResultadoDTO;
import com.agromarket.dto.PrediccionSolicitudForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.HistorialPrecio;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class PrediccionPrecioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private HistorialPrecioService historialPrecioService;

    @Autowired
    private PrediccionPrecioService prediccionPrecioService;

    @Test
    void registraHistorialYValidaPrecioYFecha() {
        Producto producto = crearProducto("pred_prod1@agromarket.test", "Café pergamino");

        HistorialPrecioForm valido = crearHistorialForm(
                producto.getId(), "14000", "kg", "Cundinamarca", LocalDate.now().minusDays(1), "Corabastos");
        HistorialPrecio guardado = historialPrecioService.registrar(valido);
        assertNotNull(guardado.getId());
        assertEquals(1, historialPrecioService.consultarHistorial(producto.getId(), "Cundinamarca", "kg").size());

        HistorialPrecioForm precioCero = crearHistorialForm(
                producto.getId(), "0", "kg", "Cundinamarca", LocalDate.now(), "Corabastos");
        assertThrows(IllegalArgumentException.class, () -> historialPrecioService.registrar(precioCero));

        HistorialPrecioForm precioNegativo = crearHistorialForm(
                producto.getId(), "-500", "kg", "Cundinamarca", LocalDate.now(), "Corabastos");
        assertThrows(IllegalArgumentException.class, () -> historialPrecioService.registrar(precioNegativo));

        HistorialPrecioForm fechaFutura = crearHistorialForm(
                producto.getId(), "14500", "kg", "Cundinamarca", LocalDate.now().plusDays(2), "Corabastos");
        assertThrows(IllegalArgumentException.class, () -> historialPrecioService.registrar(fechaFutura));

        HistorialPrecioForm regionLarga = crearHistorialForm(
                producto.getId(), "14500", "kg", "X".repeat(101), LocalDate.now(), "Corabastos");
        assertThrows(IllegalArgumentException.class, () -> historialPrecioService.registrar(regionLarga));
    }

    @Test
    void noGeneraPrediccionParaProductoNoDisponible() {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Predicción");
        reg.setCorreo("pred_prod_pendiente@agromarket.test");
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm form = new ProductoForm();
        form.setNombre("Producto pendiente de aprobación");
        form.setDescripcion("Producto de prueba para predicción.");
        form.setCategoriaId(cat.getId());
        form.setPrecio(new BigDecimal("3000"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(100);
        form.setDepartamento("Boyacá");
        form.setMunicipio("Tunja");
        Producto pendiente = productoService.crear("pred_prod_pendiente@agromarket.test", form, List.of());

        for (int i = 0; i < 10; i++) {
            historialPrecioService.registrar(crearHistorialForm(
                    pendiente.getId(), String.valueOf(2000 + (i * 100)), "kg", "Boyacá",
                    LocalDate.now().minusDays(20 - (i * 2)), "SIPSA"));
        }

        PrediccionSolicitudForm solicitud = new PrediccionSolicitudForm();
        solicitud.setProductoId(pendiente.getId());
        solicitud.setRegion("Boyacá");
        solicitud.setUnidadMedida("kg");
        solicitud.setHorizonteDias(15);
        assertThrows(IllegalArgumentException.class, () -> prediccionPrecioService.generarPrediccion(solicitud));
    }

    @Test
    void noMezclaRegionesNiUnidadesYCalculaEstadisticasYRegresionLineal() {
        Producto producto = crearProducto("pred_prod2@agromarket.test", "Papa pastusa");

        // 10 registros comparables en Boyacá / kg con tendencia al alza (2000 -> 2900)
        for (int i = 0; i < 10; i++) {
            int precio = 2000 + (i * 100);
            LocalDate fecha = LocalDate.now().minusDays(20 - (i * 2));
            historialPrecioService.registrar(crearHistorialForm(
                    producto.getId(), String.valueOf(precio), "kg", "Boyacá", fecha, "SIPSA"));
        }

        // Registros en otra región y otra unidad que NO deben mezclarse
        historialPrecioService.registrar(crearHistorialForm(
                producto.getId(), "99000", "kg", "Antioquia", LocalDate.now().minusDays(1), "Mayorista"));
        historialPrecioService.registrar(crearHistorialForm(
                producto.getId(), "50000", "arroba", "Boyacá", LocalDate.now().minusDays(1), "SIPSA"));

        List<HistorialPrecio> serie = historialPrecioService.obtenerSerieComparable(producto.getId(), "Boyacá", "kg");
        assertEquals(10, serie.size());

        EstadisticasHistorialDTO stats = historialPrecioService.calcularEstadisticas(serie);
        assertEquals(new BigDecimal("2900.00"), stats.precioReciente());
        assertEquals(new BigDecimal("2450.00"), stats.precioPromedio());
        assertEquals(new BigDecimal("2000.00"), stats.precioMinimo());
        assertEquals(new BigDecimal("2900.00"), stats.precioMaximo());
        assertEquals("ALZA", stats.tendencia());

        // Pocos datos en Antioquia (solo 1 registro): se genera una estimación aproximada, no un error
        PrediccionSolicitudForm insuficientes = new PrediccionSolicitudForm();
        insuficientes.setProductoId(producto.getId());
        insuficientes.setRegion("Antioquia");
        insuficientes.setUnidadMedida("kg");
        insuficientes.setHorizonteDias(15);
        PrediccionResultadoDTO aproximada = prediccionPrecioService.generarPrediccion(insuficientes);
        assertEquals("Estimación aproximada", aproximada.prediccion().getMetodo());
        assertEquals(1, aproximada.prediccion().getCantidadDatos());
        assertEquals(new BigDecimal("99000.00"), aproximada.prediccion().getPrecioEstimado());

        // Generación y consulta de predicción válida en Boyacá / kg
        PrediccionSolicitudForm solicitud = new PrediccionSolicitudForm();
        solicitud.setProductoId(producto.getId());
        solicitud.setRegion("Boyacá");
        solicitud.setUnidadMedida("kg");
        solicitud.setHorizonteDias(15);

        PrediccionResultadoDTO resultado = prediccionPrecioService.generarPrediccion(solicitud);
        assertNotNull(resultado.prediccion().getId());
        assertEquals("Regresión lineal", resultado.prediccion().getMetodo());
        assertEquals(10, resultado.prediccion().getCantidadDatos());
        assertTrue(resultado.prediccion().getPrecioEstimado().compareTo(new BigDecimal("2900.00")) > 0);

        PrediccionResultadoDTO consultado = prediccionPrecioService.obtenerResultado(resultado.prediccion().getId());
        assertEquals(resultado.prediccion().getId(), consultado.prediccion().getId());

        // Un registro histórico posterior a la generación no debe alterar el resultado guardado
        historialPrecioService.registrar(crearHistorialForm(
                producto.getId(), "9999", "kg", "Boyacá", LocalDate.now().minusDays(1), "SIPSA"));
        PrediccionResultadoDTO consultadoTrasRegistro = prediccionPrecioService.obtenerResultado(resultado.prediccion().getId());
        assertEquals(resultado.prediccion().getCantidadDatos(), consultadoTrasRegistro.historial().size());
        assertEquals(resultado.prediccion().getCantidadDatos(), consultadoTrasRegistro.estadisticas().cantidadRegistros());

        var resumen = prediccionPrecioService.listarResumenDelDia();
        assertTrue(resumen.stream().anyMatch(r -> r.productoId().equals(producto.getId()) && r.datosSuficientes()));
        assertTrue(resumen.stream().allMatch(r -> r.precioEstimadoHoy() != null));
    }

    @Test
    void generaEstimacionAproximadaSinHistorialComparable() {
        Producto producto = crearProducto("pred_sin_historial@agromarket.test", "Queso sin historial");

        PrediccionSolicitudForm solicitud = new PrediccionSolicitudForm();
        solicitud.setProductoId(producto.getId());
        solicitud.setRegion("Boyacá");
        solicitud.setUnidadMedida("kg");
        solicitud.setHorizonteDias(7);

        PrediccionResultadoDTO resultado = prediccionPrecioService.generarPrediccion(solicitud);
        assertNotNull(resultado.prediccion().getId());
        assertEquals("Estimación aproximada", resultado.prediccion().getMetodo());
        assertEquals(0, resultado.prediccion().getCantidadDatos());
        // Sin historial comparable la referencia es el precio actual del producto (3000 en el helper)
        assertEquals(new BigDecimal("3000.00"), resultado.prediccion().getPrecioEstimado());
        assertTrue(resultado.historial().isEmpty());

        PrediccionResultadoDTO consultado = prediccionPrecioService.obtenerResultado(resultado.prediccion().getId());
        assertEquals(0, consultado.estadisticas().cantidadRegistros());
        assertEquals("SIN_DATOS", consultado.estadisticas().tendencia());
    }

    private HistorialPrecioForm crearHistorialForm(
            Long productoId, String precio, String unidad, String region, LocalDate fecha, String fuente) {
        HistorialPrecioForm form = new HistorialPrecioForm();
        form.setProductoId(productoId);
        form.setPrecio(new BigDecimal(precio));
        form.setUnidadMedida(unidad);
        form.setRegion(region);
        form.setFechaPrecio(fecha);
        form.setFuente(fuente);
        return form;
    }

    private Producto crearProducto(String correo, String nombre) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Productor Predicción");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        Categoria cat = categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0);
        ProductoForm form = new ProductoForm();
        form.setNombre(nombre);
        form.setDescripcion("Producto de prueba para predicción.");
        form.setCategoriaId(cat.getId());
        form.setPrecio(new BigDecimal("3000"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(100);
        form.setDepartamento("Boyacá");
        form.setMunicipio("Tunja");
        return productoService.aprobar(productoService.crear(correo, form, List.of()).getId());
    }
}
