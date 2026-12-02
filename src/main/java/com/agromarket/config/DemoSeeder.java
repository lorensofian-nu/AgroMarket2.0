package com.agromarket.config;

import com.agromarket.dto.PerfilForm;
import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.UsuarioRepository;
import com.agromarket.services.ProductoService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Carga datos de demostración en perfil dev cuando aún no hay productos registrados.
 */
@Component
@Profile("dev")
@Order(2)
public class DemoSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioService usuarioService;
    private final ProductoService productoService;

    public DemoSeeder(
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            UsuarioService usuarioService,
            ProductoService productoService) {
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioService = usuarioService;
        this.productoService = productoService;
    }

    @Override
    public void run(String... args) {
        if (productoRepository.count() > 0
                || usuarioRepository.existsByCorreoIgnoreCase("maria.campo@agromarket.demo")) {
            return;
        }

        registrarUsuario("María del Campo", "maria.campo@agromarket.demo", "demo123",
                "3104567890", "Cundinamarca", "Fusagasugá", false, true);
        actualizarFinca("maria.campo@agromarket.demo", "María del Campo", "3104567890",
                "Cundinamarca", "Fusagasugá", "Finca El Roble",
                "Producción familiar de café especial, hortalizas y frutales en clima templado.");

        registrarUsuario("Carlos Andes", "carlos.andes@agromarket.demo", "demo123",
                "3149876543", "Antioquia", "Sonsón", false, true);
        actualizarFinca("carlos.andes@agromarket.demo", "Carlos Andes", "3149876543",
                "Antioquia", "Sonsón", "Hacienda Tierra Fría",
                "Cultivos de aguacate Hass, tubérculos de altura y granos seleccionados.");

        registrarUsuario("Tienda La Cosecha", "comprador@agromarket.demo", "demo123",
                "3201112233", "Bogotá D.C.", "Bogotá", true, false);

        Map<String, Categoria> categoriasPorNombre = categoriaRepository.findAllByOrderByNombreAsc().stream()
                .collect(Collectors.toMap(Categoria::getNombre, c -> c, (a, b) -> a));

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

    private void crearDisponible(
            String correoProductor, Categoria categoria, String nombre, String descripcion,
            String precio, String unidad, int cantidad, String departamento, String municipio) {
        if (categoria == null) {
            return;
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
        productoService.aprobar(creado.getId());
    }
}
