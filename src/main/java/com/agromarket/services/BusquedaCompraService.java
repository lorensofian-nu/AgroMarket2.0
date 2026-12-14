package com.agromarket.services;

import com.agromarket.dto.BusquedaCompraForm;
import com.agromarket.entities.BusquedaCompra;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.BusquedaCompraRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.UsuarioRepository;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publica lo que necesitan los compradores y lo convierte en oportunidades de venta para los productores.
 */
@Service
public class BusquedaCompraService {

    private static final int MAXIMO_ACTIVAS = 10;

    private final BusquedaCompraRepository busquedaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlertaService alertaService;

    public BusquedaCompraService(
            BusquedaCompraRepository busquedaRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            AlertaService alertaService) {
        this.busquedaRepository = busquedaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.alertaService = alertaService;
    }

    /**
     * Guarda la búsqueda y avisa una sola vez a cada productor con un producto disponible que coincide.
     */
    @Transactional
    public BusquedaCompra publicar(String correoComprador, BusquedaCompraForm form) {
        Usuario comprador = buscarUsuario(correoComprador);
        if (form.getCantidad() == null || form.getCantidad() < 1) {
            throw new IllegalArgumentException("La cantidad debe ser al menos 1.");
        }
        if (form.getUnidad() == null || form.getUnidad().trim().isEmpty()) {
            throw new IllegalArgumentException("La unidad es obligatoria.");
        }
        String producto = form.getProducto() == null ? "" : form.getProducto().trim();
        if (palabras(producto).isEmpty()) {
            throw new IllegalArgumentException("Escribe el nombre del producto que buscas.");
        }
        if (busquedaRepository.existsByCompradorIdAndActivaTrueAndProductoIgnoreCase(comprador.getId(), producto)) {
            throw new IllegalArgumentException("Ya tienes una búsqueda activa de ese producto.");
        }
        if (busquedaRepository.countByCompradorIdAndActivaTrue(comprador.getId()) >= MAXIMO_ACTIVAS) {
            throw new IllegalArgumentException(
                    "Puedes tener máximo " + MAXIMO_ACTIVAS + " búsquedas activas. Cierra alguna para continuar.");
        }

        BusquedaCompra busqueda = new BusquedaCompra();
        busqueda.setComprador(comprador);
        busqueda.setProducto(producto);
        busqueda.setCantidad(form.getCantidad());
        busqueda.setUnidad(form.getUnidad().trim().toLowerCase(Locale.ROOT));
        String departamento = form.getDepartamento();
        busqueda.setDepartamento(departamento == null || departamento.isBlank() ? null : departamento.trim());

        Collection<Producto> coincidencias = buscarCoincidencias(busqueda);
        busqueda.setProductoresAvisados(coincidencias.size());
        BusquedaCompra guardada = busquedaRepository.save(busqueda);
        coincidencias.forEach(coincidencia -> alertaService.avisarOportunidad(guardada, coincidencia));
        return guardada;
    }

    @Transactional(readOnly = true)
    public List<BusquedaCompra> listar(String correoComprador) {
        return busquedaRepository.findByCompradorIdOrderByIdDesc(buscarUsuario(correoComprador).getId());
    }

    @Transactional
    public void cerrar(Long busquedaId, String correoComprador) {
        BusquedaCompra busqueda = busquedaRepository
                .findByIdAndCompradorId(busquedaId, buscarUsuario(correoComprador).getId())
                .orElseThrow(() -> new IllegalArgumentException("Búsqueda no encontrada o sin permisos."));
        busqueda.setActiva(false);
    }

    /** Devuelve un producto por productor: el más reciente que coincide. */
    private Collection<Producto> buscarCoincidencias(BusquedaCompra busqueda) {
        Map<Long, Producto> porProductor = new LinkedHashMap<>();
        for (Producto producto : productoRepository.buscarOportunidades(busqueda.getCantidad(), busqueda.getUnidad())) {
            Usuario productor = producto.getProductor();
            if (productor.isActivo()
                    && !productor.getId().equals(busqueda.getComprador().getId())
                    && coincideNombre(busqueda.getProducto(), producto.getNombre())
                    && coincideDepartamento(busqueda.getDepartamento(), producto.getDepartamento())) {
                porProductor.putIfAbsent(productor.getId(), producto);
            }
        }
        return porProductor.values();
    }

    /**
     * Coincide por palabras normalizadas, aceptando tildes, plurales y búsquedas parciales razonables.
     * No usa una comparación exacta del nombre completo del producto.
     */
    static boolean coincideNombre(String buscado, String publicado) {
        Set<String> necesarias = palabras(buscado);
        Set<String> disponibles = palabras(publicado);
        return !necesarias.isEmpty()
                && necesarias.stream().allMatch(necesaria -> disponibles.stream()
                        .anyMatch(disponible -> coincidePalabra(necesaria, disponible)));
    }

    private static boolean coincidePalabra(String buscada, String publicada) {
        if (buscada.equals(publicada)) {
            return true;
        }
        if (buscada.length() >= 5 && publicada.startsWith(buscada)) {
            return publicada.length() - buscada.length() <= 3;
        }
        return buscada.length() >= 4
                && publicada.length() >= 4
                && distanciaEdicion(buscada, publicada) <= 1;
    }

    private static int distanciaEdicion(String primera, String segunda) {
        int[] anterior = new int[segunda.length() + 1];
        int[] actual = new int[segunda.length() + 1];
        for (int j = 0; j <= segunda.length(); j++) {
            anterior[j] = j;
        }
        for (int i = 1; i <= primera.length(); i++) {
            actual[0] = i;
            for (int j = 1; j <= segunda.length(); j++) {
                int costo = primera.charAt(i - 1) == segunda.charAt(j - 1) ? 0 : 1;
                actual[j] = Math.min(
                        Math.min(actual[j - 1] + 1, anterior[j] + 1),
                        anterior[j - 1] + costo);
            }
            int[] intercambio = anterior;
            anterior = actual;
            actual = intercambio;
        }
        return anterior[segunda.length()];
    }

    private static boolean coincideDepartamento(String buscado, String publicado) {
        return buscado == null || sinTildes(buscado).equals(sinTildes(publicado));
    }

    private static Set<String> palabras(String texto) {
        return Arrays.stream(sinTildes(texto).split("[^a-z0-9]+"))
                .filter(palabra -> palabra.length() > 2)
                .map(palabra -> palabra.length() > 3 ? palabra.replaceFirst("(es|s|e)$", "") : palabra)
                .collect(Collectors.toSet());
    }

    private static String sinTildes(String texto) {
        return Normalizer.normalize(texto.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }
}
