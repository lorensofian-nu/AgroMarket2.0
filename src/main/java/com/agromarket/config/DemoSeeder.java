package com.agromarket.config;

import com.agromarket.dto.HistorialPrecioForm;
import com.agromarket.dto.PerfilForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.HistorialPrecioRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.UsuarioRepository;
import com.agromarket.services.HistorialPrecioService;
import com.agromarket.services.ProductoService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Carga datos de demostración en perfil dev cuando aún no hay productos o historial registrados.
 */
@Component
@Profile("dev")
@Order(2)
public class DemoSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final HistorialPrecioRepository historialPrecioRepository;
    private final UsuarioService usuarioService;
    private final ProductoService productoService;
    private final HistorialPrecioService historialPrecioService;

    public DemoSeeder(
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            HistorialPrecioRepository historialPrecioRepository,
            UsuarioService usuarioService,
            ProductoService productoService,
            HistorialPrecioService historialPrecioService) {
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.historialPrecioRepository = historialPrecioRepository;
        this.usuarioService = usuarioService;
        this.productoService = productoService;
        this.historialPrecioService = historialPrecioService;
    }

    @Override
    public void run(String... args) {
        Map<String, Categoria> categoriasPorNombre = categoriaRepository.findAllByOrderByNombreAsc().stream()
                .collect(Collectors.toMap(Categoria::getNombre, c -> c, (a, b) -> a));

        if (productoRepository.count() == 0
                && !usuarioRepository.existsByCorreoIgnoreCase("maria.campo@agromarket.demo")) {
            poblarUsuariosYProductosBase(categoriasPorNombre);
        }

        if (historialPrecioRepository.count() == 0) {
            poblarCanastaYHistorialPrecios(categoriasPorNombre);
        }
    }

    private void poblarUsuariosYProductosBase(Map<String, Categoria> categoriasPorNombre) {

        crearDisponible("maria.campo@agromarket.demo", categoriasPorNombre.get("Café y cacao"),
                "Café pergamino especial",
                "Café arábica lavado de altura, secado al sol con notas dulces y achocolatadas.",
                "14200", "kg", 1200, "Cundinamarca", "Fusagasugá");

        crearDisponible("carlos.andes@agromarket.demo", categoriasPorNombre.get("Frutas"),
                "Aguacate Hass de exportación",
                "Aguacate Hass recién cosechado, calibre parejo ideal para comercios y restaurantes.",
                "6300", "kg", 450, "Antioquia", "Sonsón");

        crearDisponible("carlos.andes@agromarket.demo", categoriasPorNombre.get("Tubérculos y raíces"),
                "Papa pastusa seleccionada",
                "Papa pastusa lavada y clasificada directamente desde cultivos del altiplano.",
                "1750", "kg", 3000, "Boyacá", "Ventaquemada");

        crearDisponible("maria.campo@agromarket.demo", categoriasPorNombre.get("Verduras y hortalizas"),
                "Zanahoria orgánica fresca",
                "Zanahoria dulce cultivada sin agroquímicos sintéticos, cosecha semanal.",
                "1600", "kg", 700, "Cundinamarca", "Chipaque");

        crearDisponible("maria.campo@agromarket.demo", categoriasPorNombre.get("Café y cacao"),
                "Cacao en grano fermentado",
                "Cacao fino de aroma con fermentación controlada de 6 días.",
                "11500", "kg", 600, "Santander", "San Vicente de Chucurí");

        crearDisponible("carlos.andes@agromarket.demo", categoriasPorNombre.get("Granos y cereales"),
                "Fríjol cargamanto rojo",
                "Grano limpio, seco y seleccionado de cosecha reciente.",
                "8400", "kg", 500, "Antioquia", "El Carmen de Viboral");

        crearDisponible("maria.campo@agromarket.demo", categoriasPorNombre.get("Frutas"),
                "Banano criollo de urabá",
                "Racimos frescos seleccionados para distribución mayorista y fruvers.",
                "1900", "kg", 2200, "Antioquia", "Apartadó");

        crearDisponible("carlos.andes@agromarket.demo", categoriasPorNombre.get("Lácteos y derivados"),
                "Queso campesino artesanal",
                "Queso fresco prensado elaborado diariamente con leche entera de pastoreo.",
                "12800", "kg", 120, "Boyacá", "Paipa");
    }

    private void poblarCanastaYHistorialPrecios(Map<String, Categoria> categoriasPorNombre) {
        if (!usuarioRepository.existsByCorreoIgnoreCase("maria.campo@agromarket.demo")) {
            return;
        }
        List<Producto> existentes = productoRepository.findByEstadoOrderByFechaCreacionDesc(EstadoProducto.DISPONIBLE);
        Producto papa = buscarPorNombreContiene(existentes, "papa");
        Producto tomate = buscarPorNombreContiene(existentes, "tomate");
        Producto cebolla = buscarPorNombreContiene(existentes, "cebolla");
        Producto cafe = buscarPorNombreContiene(existentes, "café");

        if (tomate == null && categoriasPorNombre.get("Verduras y hortalizas") != null) {
            tomate = crearDisponible("maria.campo@agromarket.demo", categoriasPorNombre.get("Verduras y hortalizas"),
                    "Tomate chonto fresco",
                    "Tomate chonto de invernadero, firme y uniforme para plaza o restaurante.",
                    "3400", "kg", 850, "Cundinamarca", "Fusagasugá");
        }
        if (cebolla == null && categoriasPorNombre.get("Verduras y hortalizas") != null) {
            cebolla = crearDisponible("maria.campo@agromarket.demo", categoriasPorNombre.get("Verduras y hortalizas"),
                    "Cebolla cabezona blanca",
                    "Cebolla cabezona limpia y clasificada de cosecha reciente.",
                    "2350", "kg", 950, "Boyacá", "Tibasosa");
        }

        registrarSerieDemo(papa, new int[]{1620, 1650, 1640, 1680, 1700, 1710, 1690, 1720, 1730, 1750, 1760, 1780}, "SIPSA / Corabastos");
        registrarSerieDemo(tomate, new int[]{3600, 3550, 3520, 3490, 3510, 3460, 3430, 3450, 3410, 3380, 3400, 3360}, "SIPSA / Corabastos");
        registrarSerieDemo(cebolla, new int[]{2100, 2120, 2150, 2140, 2180, 2200, 2210, 2240, 2260, 2290, 2310, 2350}, "SIPSA / Boyacá");
        registrarSerieDemo(cafe, new int[]{13800, 13850, 13900, 13950, 14000, 14020, 14080, 14100, 14120, 14160, 14190, 14220}, "FNC / Referencia");
    }

    private Producto buscarPorNombreContiene(List<Producto> productos, String texto) {
        return productos.stream()
                .filter(p -> p.getNombre().toLowerCase().contains(texto))
                .findFirst()
                .orElse(null);
    }

    private void registrarSerieDemo(Producto producto, int[] precios, String fuente) {
        if (producto == null) {
            return;
        }
        LocalDate hoy = LocalDate.now();
        for (int i = 0; i < precios.length; i++) {
            HistorialPrecioForm form = new HistorialPrecioForm();
            form.setProductoId(producto.getId());
            form.setPrecio(BigDecimal.valueOf(precios[i]));
            form.setUnidadMedida(producto.getUnidadVenta());
            form.setRegion(producto.getDepartamento());
            form.setFechaPrecio(hoy.minusDays((precios.length - i) * 2L));
            form.setFuente(fuente);
            historialPrecioService.registrar(form);
        }
    }

    private void registrarUsuario(
            String nombre, String correo, String password, String telefono,
            String departamento, String municipio, boolean comprador, boolean productor) {
        RegistroForm form = new RegistroForm();
        form.setNombre(nombre);
        form.setCorreo(correo);
        form.setPassword(password);
        form.setConfirmarPassword(password);
        form.setTelefono(telefono);
        form.setDepartamento(departamento);
        form.setMunicipio(municipio);
        form.setRolComprador(comprador);
        form.setRolProductor(productor);
        usuarioService.registrar(form);
    }

    private void actualizarFinca(
            String correo, String nombre, String telefono, String depto, String municipio,
            String nombreFinca, String descripcion) {
        PerfilForm form = new PerfilForm();
        form.setNombre(nombre);
        form.setTelefono(telefono);
        form.setDepartamento(depto);
        form.setMunicipio(municipio);
        form.setNombreFinca(nombreFinca);
        form.setDescripcionFinca(descripcion);
        form.setDepartamentoFinca(depto);
        form.setMunicipioFinca(municipio);
        usuarioService.actualizarPerfil(correo, form);
    }

    private Producto crearDisponible(
            String correoProductor, Categoria categoria, String nombre, String descripcion,
            String precio, String unidad, int cantidad, String departamento, String municipio) {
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
        form.setDepartamento(departamento);
        form.setMunicipio(municipio);
        Producto creado = productoService.crear(correoProductor, form, List.of());
        return productoService.aprobar(creado.getId());
    }
}
