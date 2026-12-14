package com.agromarket.config;

import com.agromarket.dto.HistorialPrecioForm;
import com.agromarket.dto.MovimientoInventarioForm;
import com.agromarket.dto.PerfilForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.ImagenProducto;
import com.agromarket.entities.Producto;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.HistorialPrecioRepository;
import com.agromarket.repositories.ImagenProductoRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.UsuarioRepository;
import com.agromarket.services.HistorialPrecioService;
import com.agromarket.services.InventarioService;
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
 * Carga datos de demostración en perfil dev (usuarios, productos y movimientos iniciales de inventario).
 */
@Component
@Profile("dev")
@Order(2)
public class DemoSeeder implements CommandLineRunner {

    public static final String PRODUCTOR_DEMO_CORREO = "productor@agromarket.demo";
    public static final String DEMO_PASSWORD = "demo123";

    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final ImagenProductoRepository imagenProductoRepository;
    private final HistorialPrecioRepository historialPrecioRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioService usuarioService;
    private final ProductoService productoService;
    private final InventarioService inventarioService;
    private final HistorialPrecioService historialPrecioService;

    public DemoSeeder(
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            ImagenProductoRepository imagenProductoRepository,
            HistorialPrecioRepository historialPrecioRepository,
            UsuarioService usuarioService,
            ProductoService productoService,
            InventarioService inventarioService,
            HistorialPrecioService historialPrecioService) {
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.imagenProductoRepository = imagenProductoRepository;
        this.historialPrecioRepository = historialPrecioRepository;
        this.usuarioService = usuarioService;
        this.productoService = productoService;
        this.inventarioService = inventarioService;
        this.historialPrecioService = historialPrecioService;
    }

    @Override
    public void run(String... args) {
        Map<String, Categoria> categoriasPorNombre = categoriaRepository.findAllByOrderByNombreAsc().stream()
                .collect(Collectors.toMap(Categoria::getNombre, c -> c, (a, b) -> a));

        if (productoRepository.count() == 0
                && !usuarioRepository.existsByCorreoIgnoreCase("maria.campo@agromarket.demo")) {
            seedCatalogoDemo(categoriasPorNombre);
        }

        if (!usuarioRepository.existsByCorreoIgnoreCase(PRODUCTOR_DEMO_CORREO)) {
            seedInventarioDemo(categoriasPorNombre);
        }

        if (historialPrecioRepository.count() == 0) {
            poblarCanastaYHistorialPrecios(categoriasPorNombre);
        }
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
            tomate = crearProductoDemo("maria.campo@agromarket.demo", categoriasPorNombre.get("Verduras y hortalizas"),
                    "Tomate chonto fresco",
                    "Tomate chonto de invernadero, firme y uniforme para plaza o restaurante.",
                    "3400", "kg", 850, null, "Cundinamarca", "Fusagasugá");
        }
        if (cebolla == null && categoriasPorNombre.get("Verduras y hortalizas") != null) {
            cebolla = crearProductoDemo("maria.campo@agromarket.demo", categoriasPorNombre.get("Verduras y hortalizas"),
                    "Cebolla cabezona blanca",
                    "Cebolla cabezona limpia y clasificada de cosecha reciente.",
                    "2350", "kg", 950, null, "Boyacá", "Tibasosa");
        }

        registrarSerieDemo(papa, new int[]{1620, 1650, 1640, 1680, 1700, 1710, 1690, 1720, 1730, 1750, 1760, 1780}, "SIPSA / Corabastos");
        registrarSerieDemo(tomate, new int[]{3600, 3550, 3520, 3490, 3510, 3460, 3430, 3450, 3410, 3380, 3400, 3360}, "SIPSA / Corabastos");
        registrarSerieDemo(cebolla, new int[]{2100, 2120, 2150, 2140, 2180, 2200, 2210, 2240, 2260, 2290, 2310, 2350}, "SIPSA / Boyacá");
        registrarSerieDemo(cafe, new int[]{13800, 13850, 13900, 13950, 14000, 14020, 14080, 14100, 14120, 14160, 14190, 14220}, "FNC / Referencia");
    }

    private Producto buscarPorNombreContiene(List<Producto> productos, String texto) {
        String buscado = sinTildes(texto);
        return productos.stream()
                .filter(p -> sinTildes(p.getNombre()).contains(buscado))
                .findFirst()
                .orElse(null);
    }

    private String sinTildes(String texto) {
        return java.text.Normalizer.normalize(texto.toLowerCase(java.util.Locale.ROOT),
                        java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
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

    private void seedCatalogoDemo(Map<String, Categoria> categoriasPorNombre) {
        registrarUsuario("María del Campo", "maria.campo@agromarket.demo", DEMO_PASSWORD,
                "3104567890", "Cundinamarca", "Fusagasugá", false, true);
        actualizarFinca("maria.campo@agromarket.demo", "María del Campo", "3104567890",
                "Cundinamarca", "Fusagasugá", "Finca El Roble",
                "Producción familiar de café especial, hortalizas y frutales en clima templado.");

        registrarUsuario("Carlos Andes", "carlos.andes@agromarket.demo", DEMO_PASSWORD,
                "3149876543", "Antioquia", "Sonsón", false, true);
        actualizarFinca("carlos.andes@agromarket.demo", "Carlos Andes", "3149876543",
                "Antioquia", "Sonsón", "Hacienda Tierra Fría",
                "Cultivos de aguacate Hass, tubérculos de altura y granos seleccionados.");

        registrarUsuario("Tienda La Cosecha", "comprador@agromarket.demo", DEMO_PASSWORD,
                "3201112233", "Bogotá D.C.", "Bogotá", true, false);

        crearProductoDemo("maria.campo@agromarket.demo", categoriasPorNombre.get("Café y cacao"),
                "Café pergamino especial",
                "Café arábica lavado de altura, secado al sol con notas dulces y achocolatadas.",
                "14200", "kg", 1200, null, "Cundinamarca", "Fusagasugá");

        crearProductoDemo("carlos.andes@agromarket.demo", categoriasPorNombre.get("Frutas"),
                "Aguacate Hass de exportación",
                "Aguacate Hass recién cosechado, calibre parejo ideal para comercios y restaurantes.",
                "6300", "kg", 450, null, "Antioquia", "Sonsón");

        crearProductoDemo("carlos.andes@agromarket.demo", categoriasPorNombre.get("Tubérculos y raíces"),
                "Papa pastusa seleccionada",
                "Papa pastusa lavada y clasificada directamente desde cultivos del altiplano.",
                "1750", "kg", 3000, null, "Boyacá", "Ventaquemada");

        crearProductoDemo("maria.campo@agromarket.demo", categoriasPorNombre.get("Verduras y hortalizas"),
                "Zanahoria orgánica fresca",
                "Zanahoria dulce cultivada sin agroquímicos sintéticos, cosecha semanal.",
                "1600", "kg", 700, null, "Cundinamarca", "Chipaque");

        crearProductoDemo("maria.campo@agromarket.demo", categoriasPorNombre.get("Café y cacao"),
                "Cacao en grano fermentado",
                "Cacao fino de aroma con fermentación controlada de 6 días.",
                "11500", "kg", 600, null, "Santander", "San Vicente de Chucurí");

        crearProductoDemo("carlos.andes@agromarket.demo", categoriasPorNombre.get("Granos y cereales"),
                "Fríjol cargamanto rojo",
                "Grano limpio, seco y seleccionado de cosecha reciente.",
                "8400", "kg", 500, null, "Antioquia", "El Carmen de Viboral");

        crearProductoDemo("maria.campo@agromarket.demo", categoriasPorNombre.get("Frutas"),
                "Banano criollo de urabá",
                "Racimos frescos seleccionados para distribución mayorista y fruvers.",
                "1900", "kg", 2200, null, "Antioquia", "Apartadó");

        crearProductoDemo("carlos.andes@agromarket.demo", categoriasPorNombre.get("Lácteos y derivados"),
                "Queso campesino artesanal",
                "Queso fresco prensado elaborado diariamente con leche entera de pastoreo.",
                "12800", "kg", 120, null, "Boyacá", "Paipa");
    }

    private void seedInventarioDemo(Map<String, Categoria> categoriasPorNombre) {
        registrarUsuario("Carlos Méndez (Demo)", PRODUCTOR_DEMO_CORREO, DEMO_PASSWORD,
                "3104567890", "Boyacá", "Tunja", false, true);
        actualizarFinca(PRODUCTOR_DEMO_CORREO, "Carlos Méndez (Demo)", "3104567890",
                "Boyacá", "Tunja", "Finca El Roble",
                "Producción agrícola familiar con control directo de inventario.");

        Producto papa = crearProductoDemo(PRODUCTOR_DEMO_CORREO,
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

        crearProductoDemo(PRODUCTOR_DEMO_CORREO,
                categoriasPorNombre.get("Frutas"),
                "Aguacate Hass de exportación",
                "Aguacate Hass recién cosechado, calibre parejo ideal para comercios.",
                "6300", "kg", 8, 10, "Antioquia", "Rionegro");

        Producto fresa = crearProductoDemo(PRODUCTOR_DEMO_CORREO,
                categoriasPorNombre.get("Frutas"),
                "Fresa fresca de altura",
                "Fresa seleccionada de primera calidad, cosecha semanal.",
                "5400", "kg", 15, 5, "Cundinamarca", "Sibaté");
        if (fresa != null) {
            productoService.marcarAgotado(fresa.getId(), PRODUCTOR_DEMO_CORREO);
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

    private Producto crearProductoDemo(
            String correoProductor, Categoria categoria, String nombre, String descripcion,
            String precio, String unidad, int cantidad, Integer stockMinimo,
            String departamento, String municipio) {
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
        if (stockMinimo != null) {
            form.setStockMinimo(stockMinimo);
        }
        form.setDepartamento(departamento);
        form.setMunicipio(municipio);
        Producto creado = productoService.crear(correoProductor, form, List.of());
        Producto aprobado = productoService.aprobar(creado.getId());
        agregarImagenDemo(aprobado, imagenParaProducto(nombre));
        return aprobado;
    }

    private void agregarImagenDemo(Producto producto, String url) {
        ImagenProducto imagen = new ImagenProducto();
        imagen.setProducto(producto);
        imagen.setUrl(url);
        imagen.setPublicId(null);
        imagen.setOrden(0);
        imagenProductoRepository.save(imagen);
    }

    private String imagenParaProducto(String nombre) {
        String producto = nombre.toLowerCase(java.util.Locale.ROOT);
        if (producto.contains("café")) {
            return "/images/products/cafe.svg";
        }
        if (producto.contains("aguacate")) {
            return "/images/products/aguacate.svg";
        }
        if (producto.contains("papa")) {
            return "/images/products/papa.svg";
        }
        if (producto.contains("zanahoria")) {
            return "/images/products/zanahoria.svg";
        }
        if (producto.contains("cacao")) {
            return "/images/products/cacao.svg";
        }
        if (producto.contains("fríjol") || producto.contains("frijol")) {
            return "/images/products/frijol.svg";
        }
        if (producto.contains("banano")) {
            return "/images/products/banano.svg";
        }
        if (producto.contains("fresa")) {
            return "/images/products/fresa.svg";
        }
        if (producto.contains("tomate")) {
            return "/images/products/tomate.svg";
        }
        if (producto.contains("cebolla")) {
            return "/images/products/cebolla.svg";
        }
        if (producto.contains("queso")) {
            return "/images/products/queso.svg";
        }
        return "/images/products/zanahoria.svg";
    }
}
