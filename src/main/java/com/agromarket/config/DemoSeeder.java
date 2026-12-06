package com.agromarket.config;

import com.agromarket.dto.MovimientoInventarioForm;
import com.agromarket.dto.PerfilForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.Producto;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.UsuarioRepository;
import com.agromarket.services.InventarioService;
import com.agromarket.services.ProductoService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Crea una cuenta de productor de prueba y productos iniciales para visualizar el módulo de inventario.
 */
@Component
@Order(2)
public class DemoSeeder implements CommandLineRunner {

    public static final String PRODUCTOR_DEMO_CORREO = "productor@agromarket.demo";
    public static final String DEMO_PASSWORD = "demo123";

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioService usuarioService;
    private final ProductoService productoService;
    private final InventarioService inventarioService;

    public DemoSeeder(
            UsuarioRepository usuarioRepository,
            CategoriaRepository categoriaRepository,
            UsuarioService usuarioService,
            ProductoService productoService,
            InventarioService inventarioService) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioService = usuarioService;
        this.productoService = productoService;
        this.inventarioService = inventarioService;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.existsByCorreoIgnoreCase(PRODUCTOR_DEMO_CORREO)) {
            return;
        }

        registrarProductorDemo();

        Map<String, Categoria> categoriasPorNombre = categoriaRepository.findAllByOrderByNombreAsc().stream()
                .collect(Collectors.toMap(Categoria::getNombre, c -> c, (a, b) -> a));

        Producto papa = crearProductoDemo(
                categoriasPorNombre.get("Tubérculos y raíces"),
                "Papa pastusa seleccionada",
                "Papa pastusa lavada y clasificada directamente desde cultivos del altiplano.",
                "1750", "kg", 40, 10, "Boyacá", "Tunja");
        if (papa != null) {
            MovimientoInventarioForm salida = new MovimientoInventarioForm();
            salida.setProductoId(papa.getId());
            salida.setTipo(TipoMovimientoInventario.SALIDA);
            salida.setCantidad(10);
            salida.setMotivo("Venta directa en plaza local");
            inventarioService.registrarMovimiento(PRODUCTOR_DEMO_CORREO, salida);
        }

        crearProductoDemo(
                categoriasPorNombre.get("Frutas"),
                "Aguacate Hass de exportación",
                "Aguacate Hass recién cosechado, calibre parejo ideal para comercios.",
                "6300", "kg", 8, 10, "Antioquia", "Rionegro");

        Producto fresa = crearProductoDemo(
                categoriasPorNombre.get("Frutas"),
                "Fresa fresca de altura",
                "Fresa seleccionada de primera calidad, cosecha semanal.",
                "5400", "kg", 15, 5, "Cundinamarca", "Sibaté");
        if (fresa != null) {
            productoService.marcarAgotado(fresa.getId(), PRODUCTOR_DEMO_CORREO);
        }
    }

    private void registrarProductorDemo() {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Carlos Méndez (Demo)");
        reg.setCorreo(PRODUCTOR_DEMO_CORREO);
        reg.setPassword(DEMO_PASSWORD);
        reg.setConfirmarPassword(DEMO_PASSWORD);
        reg.setTelefono("3104567890");
        reg.setDepartamento("Boyacá");
        reg.setMunicipio("Tunja");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        PerfilForm perfil = new PerfilForm();
        perfil.setNombre("Carlos Méndez (Demo)");
        perfil.setTelefono("3104567890");
        perfil.setDepartamento("Boyacá");
        perfil.setMunicipio("Tunja");
        perfil.setNombreFinca("Finca El Roble");
        perfil.setDescripcionFinca("Producción agrícola familiar con control directo de inventario.");
        perfil.setDepartamentoFinca("Boyacá");
        perfil.setMunicipioFinca("Tunja");
        usuarioService.actualizarPerfil(PRODUCTOR_DEMO_CORREO, perfil);
    }

    private Producto crearProductoDemo(
            Categoria categoria,
            String nombre,
            String descripcion,
            String precio,
            String unidad,
            int cantidad,
            int stockMinimo,
            String departamento,
            String municipio) {
        if (categoria == null) {
            return null;
        }
        ProductoForm form = new ProductoForm();
        form.setNombre(nombre);
        form.setDescripcion(descripcion);
        form.setCategoriaId(categoria.getId());
        form.setPrecio(new BigDecimal(precio));
        form.setUnidadVenta(unidad);
        form.setCantidadDisponible(cantidad);
        form.setStockMinimo(stockMinimo);
        form.setDepartamento(departamento);
        form.setMunicipio(municipio);
        Producto creado = productoService.crear(PRODUCTOR_DEMO_CORREO, form, List.of());
        return productoService.aprobar(creado.getId());
    }
}
