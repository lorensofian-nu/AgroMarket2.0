package com.agromarket.services;

import com.agromarket.dto.CicloForm;
import com.agromarket.dto.CostoForm;
import com.agromarket.dto.DesgloseCostoDTO;
import com.agromarket.dto.IndicadoresCostoDTO;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.dto.ResumenCicloDTO;
import com.agromarket.dto.ResumenCostosDTO;
import com.agromarket.dto.SolicitudForm;
import com.agromarket.dto.VentaForm;
import com.agromarket.entities.CategoriaCosto;
import com.agromarket.entities.CicloProduccion;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.OrigenVenta;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.TipoCosto;
import com.agromarket.entities.VentaCiclo;
import com.agromarket.repositories.CategoriaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class CostosProduccionServiceTest {

    private static final String PRODUCTOR = "costos.prod@agromarket.test";

    @Autowired
    private CostosProduccionService costosService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private SolicitudService solicitudService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void calculaCostoPorKgGananciaRentabilidadYMargen() {
        registrar(PRODUCTOR, false, true);
        CicloProduccion ciclo = crearCiclo(crearProducto(PRODUCTOR, "kg", null));

        costosService.registrarCosto(ciclo.getId(), PRODUCTOR, costo(TipoCosto.INVERSION, CategoriaCosto.INFRAESTRUCTURA, "600000"));
        costosService.registrarCosto(ciclo.getId(), PRODUCTOR, costo(TipoCosto.GASTO, CategoriaCosto.SEMILLAS, "250000"));
        costosService.registrarCosto(ciclo.getId(), PRODUCTOR, costo(TipoCosto.GASTO, CategoriaCosto.MANO_DE_OBRA, "150000"));
        costosService.actualizarCosecha(ciclo.getId(), PRODUCTOR, new BigDecimal("800"));
        costosService.registrarVenta(ciclo.getId(), PRODUCTOR, venta("500", "1800"));
        costosService.registrarVenta(ciclo.getId(), PRODUCTOR, venta("250", "2000"));

        IndicadoresCostoDTO ind = indicadores(ciclo);
        assertMonto("600000", ind.totalInversion());
        assertMonto("400000", ind.totalGastos());
        assertMonto("1000000", ind.costoTotal());
        assertMonto("1250", ind.costoPorKg());           // 1.000.000 / 800 kg
        assertMonto("750", ind.kgVendidos());
        assertMonto("1400000", ind.ingresos());          // 500×1800 + 250×2000
        assertMonto("1866.67", ind.precioPromedioKg());  // 1.400.000 / 750
        assertMonto("400000", ind.ganancia());
        assertMonto("40.0", ind.rentabilidadPorcentaje()); // 400.000 / 1.000.000
        assertMonto("28.6", ind.margenPorcentaje());       // 400.000 / 1.400.000
        assertTrue(ind.isRentable());

        List<DesgloseCostoDTO> desglose = costosService.calcularDesglose(costosService.listarCostos(ciclo));
        assertEquals(CategoriaCosto.INFRAESTRUCTURA, desglose.get(0).categoria());
        assertMonto("60.0", desglose.get(0).porcentaje());
    }

    @Test
    void indicadoresSinDivisorQuedanNulosYGananciaPuedeSerNegativa() {
        registrar(PRODUCTOR, false, true);
        CicloProduccion ciclo = crearCiclo(crearProducto(PRODUCTOR, "kg", null));
        IndicadoresCostoDTO vacio = indicadores(ciclo);
        assertNull(vacio.costoPorKg());
        assertNull(vacio.rentabilidadPorcentaje());
        assertNull(vacio.margenPorcentaje());
        assertNull(vacio.precioPromedioKg());

        costosService.registrarCosto(ciclo.getId(), PRODUCTOR, costo(TipoCosto.GASTO, CategoriaCosto.FERTILIZANTES, "300000"));
        costosService.registrarVenta(ciclo.getId(), PRODUCTOR, venta("100", "1000"));
        IndicadoresCostoDTO perdida = indicadores(ciclo);
        assertMonto("-200000", perdida.ganancia());
        assertMonto("-66.7", perdida.rentabilidadPorcentaje());
        assertFalse(perdida.isRentable());
    }

    @Test
    void soloUnCicloActivoPorProductoYCicloCerradoNoAdmiteCambios() {
        registrar(PRODUCTOR, false, true);
        Producto producto = crearProducto(PRODUCTOR, "kg", null);
        CicloProduccion ciclo = crearCiclo(producto);
        assertThrows(IllegalArgumentException.class, () -> crearCiclo(producto));

        costosService.cerrarCiclo(ciclo.getId(), PRODUCTOR);
        assertThrows(IllegalArgumentException.class, () -> costosService.registrarCosto(
                ciclo.getId(), PRODUCTOR, costo(TipoCosto.GASTO, CategoriaCosto.OTROS, "1000")));
        assertThrows(IllegalArgumentException.class, () -> costosService.registrarVenta(ciclo.getId(), PRODUCTOR, venta("1", "1")));
        assertThrows(IllegalArgumentException.class, () -> costosService.actualizarCosecha(ciclo.getId(), PRODUCTOR, BigDecimal.TEN));

        CicloProduccion nuevo = crearCiclo(producto);
        ResumenCostosDTO resumen = costosService.obtenerPanel(PRODUCTOR).resumenGeneral();
        assertEquals(1, resumen.ciclosActivos());
        assertEquals(1, resumen.ciclosCerrados());
        assertEquals(nuevo.getId(), costosService.obtenerPanel(PRODUCTOR).ciclos().get(0).ciclo().getId());
    }

    @Test
    void otroProductorNoPuedeVerNiModificarElCiclo() {
        registrar(PRODUCTOR, false, true);
        registrar("intruso@agromarket.test", false, true);
        CicloProduccion ciclo = crearCiclo(crearProducto(PRODUCTOR, "kg", null));

        assertThrows(IllegalArgumentException.class, () -> costosService.obtenerCiclo(ciclo.getId(), "intruso@agromarket.test"));
        assertThrows(IllegalArgumentException.class, () -> costosService.registrarCosto(
                ciclo.getId(), "intruso@agromarket.test", costo(TipoCosto.GASTO, CategoriaCosto.OTROS, "1000")));
        CicloForm ajeno = new CicloForm();
        ajeno.setProductoId(ciclo.getProducto().getId());
        ajeno.setNombre("Ciclo ajeno");
        assertThrows(IllegalArgumentException.class, () -> costosService.crearCiclo("intruso@agromarket.test", ajeno));
    }

    @Test
    void solicitudAceptadaGeneraVentaEnElCicloActivoYNoSePuedeEliminar() {
        registrar(PRODUCTOR, false, true);
        registrar("costos.comp@agromarket.test", true, false);
        Producto porLibra = crearProducto(PRODUCTOR, "libra", 500);
        CicloProduccion ciclo = crearCiclo(porLibra);

        Solicitud solicitud = solicitarYAceptar(porLibra, 4);
        List<VentaCiclo> ventas = costosService.listarVentas(ciclo);
        assertEquals(1, ventas.size());
        VentaCiclo venta = ventas.get(0);
        assertEquals(OrigenVenta.SOLICITUD, venta.getOrigen());
        assertEquals(solicitud.getId(), venta.getSolicitud().getId());
        assertMonto("12800", venta.getMontoTotal());   // 4 libras × $3.200
        assertMonto("2", venta.getKgVendidos());        // 4 × 500 g
        assertMonto("6400", venta.getPrecioPorKg());
        assertThrows(IllegalArgumentException.class,
                () -> costosService.eliminarVenta(ciclo.getId(), venta.getId(), PRODUCTOR));

        assertThrows(IllegalArgumentException.class, () -> solicitudService.responder(
                solicitud.getId(), PRODUCTOR, EstadoSolicitud.ACEPTADA, null));
        assertEquals(1, costosService.listarVentas(ciclo).size());
        assertEquals(null, costosService.registrarVentaDesdeSolicitud(solicitud, porLibra));
        assertEquals(1, costosService.listarVentas(ciclo).size());
    }

    @Test
    void ventaAutomaticaRespetaElPrecioVistoAlSolicitarAunqueElProductorLoCambie() {
        registrar(PRODUCTOR, false, true);
        registrar("costos.comp@agromarket.test", true, false);
        Producto producto = crearProducto(PRODUCTOR, "kg", null);
        CicloProduccion ciclo = crearCiclo(producto);

        SolicitudForm form = new SolicitudForm();
        form.setProductoId(producto.getId());
        form.setCantidadSolicitada(4);
        Solicitud solicitud = solicitudService.crear("costos.comp@agromarket.test", form);
        assertMonto("3200", solicitud.getPrecioUnitario());
        assertMonto("12800", solicitud.getTotalEstimado());

        ProductoForm edicion = productoService.cargarFormulario(productoService.buscarDetallePublico(producto.getId()));
        edicion.setPrecio(new BigDecimal("4000"));
        productoService.actualizar(producto.getId(), PRODUCTOR, edicion, List.of());

        solicitudService.responder(solicitud.getId(), PRODUCTOR, EstadoSolicitud.ACEPTADA, null);
        assertMonto("12800", costosService.listarVentas(ciclo).get(0).getMontoTotal());
    }

    @Test
    void unidadQueSoloEmpiezaPorKilogramoNoSeAsumeComoUnKg() {
        registrar(PRODUCTOR, false, true);
        registrar("costos.comp@agromarket.test", true, false);
        Producto bulto = crearProducto(PRODUCTOR, "kilogramo y medio", null);
        CicloProduccion ciclo = crearCiclo(bulto);
        solicitarYAceptar(bulto, 2);
        VentaCiclo venta = costosService.listarVentas(ciclo).get(0);
        assertNull(venta.getKgVendidos());
        assertNull(venta.getPrecioPorKg());
        assertMonto("6400", venta.getMontoTotal());
    }

    @Test
    void solicitudEnKgSinPesoConfiguradoUsaLaCantidadComoKgYSinCicloNoRegistraVenta() {
        registrar(PRODUCTOR, false, true);
        registrar("costos.comp@agromarket.test", true, false);
        Producto sinCiclo = crearProducto(PRODUCTOR, "kg", null);
        solicitarYAceptar(sinCiclo, 2);
        assertTrue(costosService.obtenerPanel(PRODUCTOR).ciclos().isEmpty());

        CicloProduccion ciclo = crearCiclo(sinCiclo);
        solicitarYAceptar(sinCiclo, 5);
        List<ResumenCicloDTO> ciclos = costosService.obtenerPanel(PRODUCTOR).ciclos();
        assertMonto("5", ciclos.get(0).indicadores().kgVendidos());
        assertMonto("16000", ciclos.get(0).indicadores().ingresos());
        assertEquals(ciclo.getId(), ciclos.get(0).ciclo().getId());
    }

    @Test
    void ventaManualSePuedeEliminarYRechazaValoresInvalidos() {
        registrar(PRODUCTOR, false, true);
        CicloProduccion ciclo = crearCiclo(crearProducto(PRODUCTOR, "kg", null));
        VentaCiclo venta = costosService.registrarVenta(ciclo.getId(), PRODUCTOR, venta("10.5", "2000"));
        assertMonto("21000", venta.getMontoTotal());
        costosService.eliminarVenta(ciclo.getId(), venta.getId(), PRODUCTOR);
        assertTrue(costosService.listarVentas(ciclo).isEmpty());

        assertThrows(IllegalArgumentException.class, () -> costosService.registrarVenta(ciclo.getId(), PRODUCTOR, venta("0", "2000")));
        assertThrows(IllegalArgumentException.class, () -> costosService.registrarVenta(ciclo.getId(), PRODUCTOR, venta("0.001", "4.99")));
        assertThrows(IllegalArgumentException.class,
                () -> costosService.actualizarCosecha(ciclo.getId(), PRODUCTOR, new BigDecimal("1000000000000")));
        assertThrows(IllegalArgumentException.class, () -> costosService.registrarCosto(
                ciclo.getId(), PRODUCTOR, costo(TipoCosto.GASTO, CategoriaCosto.OTROS, "-5")));
        assertThrows(IllegalArgumentException.class,
                () -> costosService.actualizarCosecha(ciclo.getId(), PRODUCTOR, new BigDecimal("-1")));
        CostoForm futuro = costo(TipoCosto.GASTO, CategoriaCosto.OTROS, "100");
        futuro.setFecha(LocalDate.now().plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> costosService.registrarCosto(ciclo.getId(), PRODUCTOR, futuro));
    }

    // ---------------------------------------------------------------- auxiliares

    private IndicadoresCostoDTO indicadores(CicloProduccion ciclo) {
        CicloProduccion actual = costosService.obtenerCiclo(ciclo.getId(), PRODUCTOR);
        return costosService.calcularIndicadores(
                actual.getKgCosechados(), costosService.listarCostos(actual), costosService.listarVentas(actual));
    }

    private Solicitud solicitarYAceptar(Producto producto, int cantidad) {
        SolicitudForm form = new SolicitudForm();
        form.setProductoId(producto.getId());
        form.setCantidadSolicitada(cantidad);
        Solicitud solicitud = solicitudService.crear("costos.comp@agromarket.test", form);
        return solicitudService.responder(solicitud.getId(), PRODUCTOR, EstadoSolicitud.ACEPTADA, null);
    }

    private CicloProduccion crearCiclo(Producto producto) {
        CicloForm form = new CicloForm();
        form.setProductoId(producto.getId());
        form.setNombre("Cosecha de prueba");
        form.setFechaInicio(LocalDate.now().minusDays(30));
        return costosService.crearCiclo(PRODUCTOR, form);
    }

    private static CostoForm costo(TipoCosto tipo, CategoriaCosto categoria, String monto) {
        CostoForm form = new CostoForm();
        form.setTipo(tipo);
        form.setCategoria(categoria);
        form.setDescripcion(categoria.getEtiqueta());
        form.setMonto(new BigDecimal(monto));
        return form;
    }

    private static VentaForm venta(String kg, String precioKg) {
        VentaForm form = new VentaForm();
        form.setKgVendidos(new BigDecimal(kg));
        form.setPrecioPorKg(new BigDecimal(precioKg));
        form.setComprador("Comprador de prueba");
        return form;
    }

    private static void assertMonto(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), () -> "Esperado " + esperado + " pero fue " + real);
    }

    private void registrar(String correo, boolean comprador, boolean productor) {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Usuario Costos");
        reg.setCorreo(correo);
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setRolComprador(comprador);
        reg.setRolProductor(productor);
        usuarioService.registrar(reg);
    }

    private Producto crearProducto(String correoProductor, String unidad, Integer pesoGramos) {
        ProductoForm form = new ProductoForm();
        form.setNombre("Tomate chonto");
        form.setDescripcion("Tomate fresco de invernadero.");
        form.setCategoriaId(categoriaRepository.findByActivaTrueOrderByNombreAsc().get(0).getId());
        form.setPrecio(new BigDecimal("3200"));
        form.setUnidadVenta(unidad);
        if (pesoGramos != null) {
            form.setPesoUnidadVentaGramos(pesoGramos);
            form.setStockFisicoKg(new BigDecimal("50"));
        } else {
            form.setCantidadDisponible(50);
        }
        form.setDepartamento("Cundinamarca");
        form.setMunicipio("Fusagasugá");
        Producto creado = productoService.crear(correoProductor, form, List.of());
        return productoService.aprobar(creado.getId());
    }
}
