package com.agromarket.services;

import com.agromarket.dto.ChatRespuestaDTO;
import com.agromarket.dto.ProductoRecomendadoDTO;
import com.agromarket.dto.ResumenPrediccionDiaDTO;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.ProductoRepository;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asistente conversacional AgroBot para recomendar productos según criterios,
 * consultar precios estimados del día y resolver dudas de la plataforma.
 * Usa Mistral AI con contexto RAG real de AgroMarket y respaldo local automático.
 */
@Service
public class AsistenteChatService {

    private static final Logger log = LoggerFactory.getLogger(AsistenteChatService.class);

    private static final Pattern PATRON_PRECIO_MAX = Pattern.compile(
            "(?:menos de|menor a|maximo|hasta|bajo|por debajo de)\\s*\\$?\\s*([0-9][0-9.,]*)",
            Pattern.CASE_INSENSITIVE);

    private static final Set<String> STOP_WORDS = Set.of(
            "hola", "buenas", "buenos", "dias", "tardes", "noches", "quiero", "busco",
            "necesito", "recomienda", "recomiendame", "sugiere", "sugiereme", "productos",
            "producto", "algo", "para", "con", "sin", "por", "menos", "mas", "barato",
            "baratos", "economico", "economicos", "que", "cual", "cuales", "tienes",
            "tienen", "hay", "disponible", "disponibles", "precio", "precios", "hoy",
            "comprar", "donde", "como", "puedo", "una", "unos", "unas", "del", "las", "los");

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final PrediccionPrecioService prediccionPrecioService;
    private final MistralClient mistralClient;
    private final boolean fallbackEnabled;

    public AsistenteChatService(
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            PrediccionPrecioService prediccionPrecioService,
            MistralClient mistralClient,
            @Value("${agromarket.ai.mistral.fallback-enabled:false}") boolean fallbackEnabled) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.prediccionPrecioService = prediccionPrecioService;
        this.mistralClient = mistralClient;
        this.fallbackEnabled = fallbackEnabled;
    }

    public boolean isMistralConfigured() {
        return mistralClient.isConfigured();
    }

    /**
     * Procesa la consulta del usuario extrayendo criterios reales del catálogo y predicciones
     * como contexto RAG para Mistral AI. Solo usa respaldo local si fallbackEnabled es true.
     */
    @Transactional(readOnly = true)
    public ChatRespuestaDTO responder(String mensajeOriginal) {
        if (mensajeOriginal == null || mensajeOriginal.trim().isEmpty()) {
            throw new IllegalArgumentException("Escribe una consulta para poder ayudarte.");
        }

        if (!mistralClient.isConfigured() && !fallbackEnabled) {
            throw new IllegalStateException("Mistral AI no está configurado. Define MISTRAL_API_KEY en el entorno.");
        }

        String normalizado = normalizar(mensajeOriginal);
        ChatRespuestaDTO contextoRag;

        if (esConsultaPlataforma(normalizado)) {
            contextoRag = responderConsultaPlataforma(normalizado);
        } else if (esConsultaPrediccionPrecios(normalizado)) {
            contextoRag = responderPreciosHoy();
        } else {
            contextoRag = recomendarProductos(normalizado);
        }

        if (!mistralClient.isConfigured()) {
            return contextoRag;
        }

        try {
            String systemPrompt = construirSystemPrompt(contextoRag);
            String textoMistral = mistralClient.generarRespuesta(systemPrompt, mensajeOriginal.trim());
            return new ChatRespuestaDTO(
                    textoMistral,
                    contextoRag.productos(),
                    contextoRag.sugerencias(),
                    "mistral");
        } catch (RuntimeException ex) {
            if (!fallbackEnabled) {
                log.error("Error al consultar Mistral AI (respaldo local desactivado): {}", ex.getMessage());
                throw new IllegalStateException("No fue posible obtener respuesta de Mistral AI en este momento.", ex);
            }
            log.warn("Fallo al consultar Mistral AI, usando respaldo local: {}", ex.getMessage());
            return contextoRag;
        }
    }

    private String construirSystemPrompt(ChatRespuestaDTO contextoLocal) {
        StringBuilder sb = new StringBuilder();
        sb.append("Eres AgroBot, el asistente comercial de AgroMarket Colombia. ");
        sb.append("Responde en español, de forma amable, clara y concisa (máximo 4 líneas). ");
        sb.append("REGLA ESTRICTA: Recomienda ÚNICAMENTE productos y precios que aparezcan en el contexto siguiente. ");
        sb.append("Nunca inventes productos, precios, ubicaciones ni datos que no estén en el contexto.\n\n");
        sb.append("Respuesta base del sistema:\n").append(contextoLocal.respuesta()).append("\n");

        if (!contextoLocal.productos().isEmpty()) {
            sb.append("\nProductos reales disponibles que coinciden:\n");
            for (ProductoRecomendadoDTO p : contextoLocal.productos()) {
                sb.append("- ").append(p.nombre())
                        .append(" | Categoría: ").append(p.categoria())
                        .append(" | Precio: $").append(p.precio()).append(" COP / ").append(p.unidadVenta())
                        .append(" | Ubicación: ").append(p.ubicacion())
                        .append(" | Disponible: ").append(p.cantidadDisponible()).append("\n");
            }
        }
        return sb.toString();
    }

    private ChatRespuestaDTO responderConsultaPlataforma(String normalizado) {
        if (normalizado.contains("resena") || normalizado.contains("calificar")) {
            return new ChatRespuestaDTO(
                    "Para publicar una reseña debes iniciar sesión como comprador y haber tenido al menos una solicitud en estado ACEPTADA sobre ese producto.",
                    List.of(),
                    List.of("¿Cómo envío una solicitud?", "Recomiéndame productos", "Precios estimados hoy"),
                    "local");
        }
        if (normalizado.contains("publicar") || normalizado.contains("vender") || normalizado.contains("productor")) {
            return new ChatRespuestaDTO(
                    "Para vender en AgroMarket regístrate marcando el rol Productor, ingresa a 'Mis productos' y haz clic en 'Nuevo producto'. Un administrador lo aprobará para que aparezca en el catálogo.",
                    List.of(),
                    List.of("Explorar productos baratos", "Precios estimados hoy"),
                    "local");
        }
        return new ChatRespuestaDTO(
                "Para comprar en AgroMarket: 1) Entra al catálogo y abre el producto que te interese, 2) Inicia sesión como comprador, 3) Envía una solicitud comercial indicando la cantidad. El productor la revisará y te responderá en 'Mis solicitudes'.",
                List.of(),
                List.of("Recomiéndame productos", "¿Qué hay en Cundinamarca?", "Precios estimados hoy"),
                "local");
    }

    private ChatRespuestaDTO responderPreciosHoy() {
        List<ResumenPrediccionDiaDTO> resumen = prediccionPrecioService.listarResumenDelDia().stream()
                .filter(ResumenPrediccionDiaDTO::datosSuficientes)
                .limit(4)
                .toList();

        if (resumen.isEmpty()) {
            return new ChatRespuestaDTO(
                    "Aún no hay suficientes registros históricos comparables para estimar precios de hoy. Puedes consultar o registrar datos en la sección 'Predicción de precios'.",
                    List.of(),
                    List.of("Recomiéndame productos", "¿Cómo comprar?"),
                    "local");
        }

        StringBuilder sb = new StringBuilder("Estas son las estimaciones orientativas para hoy:\n");
        for (ResumenPrediccionDiaDTO item : resumen) {
            sb.append("• ").append(item.nombreProducto())
                    .append(" (").append(item.region()).append("): $")
                    .append(item.precioEstimadoHoy().toBigInteger())
                    .append(" COP / ").append(item.unidadMedida())
                    .append(" [").append(item.tendencia()).append("]\n");
        }
        sb.append("Recuerda que son referencias orientativas basadas en historial.");

        return new ChatRespuestaDTO(
                sb.toString().trim(),
                List.of(),
                List.of("Productos por menos de 5000", "Recomiéndame frutas", "¿Cómo comprar?"),
                "local");
    }

    private ChatRespuestaDTO recomendarProductos(String normalizado) {
        List<Producto> disponibles = productoRepository.buscarCatalogoDisponible(
                null, null, null, null, PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "fechaCreacion")))
                .getContent();

        if (disponibles.isEmpty()) {
            return new ChatRespuestaDTO(
                    "En este momento no hay productos disponibles en el catálogo.",
                    List.of(),
                    List.of("¿Cómo publicar un producto?", "Precios estimados hoy"),
                    "local");
        }

        BigDecimal precioMax = extraerPrecioMaximo(normalizado);
        Categoria categoriaDetectada = detectarCategoria(normalizado);
        String regionDetectada = detectarRegion(normalizado, disponibles);
        List<String> palabrasClave = extraerPalabrasClave(normalizado);
        boolean ordenarPorBarato = normalizado.contains("barat")
                || normalizado.contains("economic")
                || normalizado.contains("menor precio");
        boolean ordenarPorStock = normalizado.contains("mayor")
                || normalizado.contains("stock")
                || normalizado.contains("cantidad")
                || normalizado.contains("lote");

        List<Producto> filtrados = disponibles.stream()
                .filter(p -> p.getEstado() == EstadoProducto.DISPONIBLE)
                .filter(p -> precioMax == null || p.getPrecio().compareTo(precioMax) <= 0)
                .filter(p -> categoriaDetectada == null || p.getCategoria().getId().equals(categoriaDetectada.getId()))
                .filter(p -> regionDetectada == null || normalizar(p.getDepartamento()).contains(regionDetectada)
                        || normalizar(p.getMunicipio()).contains(regionDetectada))
                .filter(p -> palabrasClave.isEmpty() || coincidePalabraClave(p, palabrasClave))
                .toList();

        Comparator<Producto> comparador;
        if (ordenarPorBarato) {
            comparador = Comparator.comparing(Producto::getPrecio);
        } else if (ordenarPorStock) {
            comparador = Comparator.comparing(Producto::getCantidadDisponible).reversed();
        } else {
            comparador = Comparator.comparing(Producto::getFechaCreacion).reversed();
        }

        List<Producto> seleccionados = filtrados.stream()
                .sorted(comparador)
                .limit(4)
                .toList();

        if (seleccionados.isEmpty()) {
            List<ProductoRecomendadoDTO> sugeridos = disponibles.stream()
                    .sorted(comparador)
                    .limit(3)
                    .map(this::toDTO)
                    .toList();
            return new ChatRespuestaDTO(
                    "No encontré coincidencias exactas con todos esos criterios, pero te sugiero estas opciones disponibles en el catálogo:",
                    sugeridos,
                    List.of("Productos por menos de 10000", "Precios estimados hoy", "¿Cómo comprar?"),
                    "local");
        }

        StringBuilder msg = new StringBuilder("Te recomiendo ");
        msg.append(seleccionados.size() == 1 ? "este producto" : "estas " + seleccionados.size() + " opciones");
        if (categoriaDetectada != null) {
            msg.append(" en ").append(categoriaDetectada.getNombre());
        }
        if (regionDetectada != null) {
            msg.append(" en la zona de ").append(regionDetectada);
        }
        if (precioMax != null) {
            msg.append(" hasta $").append(precioMax.toBigInteger()).append(" COP");
        }
        msg.append(":");

        return new ChatRespuestaDTO(
                msg.toString(),
                seleccionados.stream().map(this::toDTO).toList(),
                List.of("Precios estimados hoy", "Productos con mayor stock", "¿Cómo comprar?"),
                "local");
    }

    private ProductoRecomendadoDTO toDTO(Producto p) {
        return new ProductoRecomendadoDTO(
                p.getId(),
                p.getNombre(),
                p.getCategoria().getNombre(),
                p.getPrecio(),
                p.getUnidadVenta(),
                p.getMunicipio() + ", " + p.getDepartamento(),
                p.getCantidadDisponible(),
                "/catalogo/" + p.getId());
    }

    private boolean esConsultaPlataforma(String normalizado) {
        return (normalizado.contains("como") && (normalizado.contains("compr") || normalizado.contains("public") || normalizado.contains("vend") || normalizado.contains("env")))
                || normalizado.contains("solicitud")
                || normalizado.contains("resena")
                || normalizado.contains("calificar")
                || normalizado.contains("ayuda");
    }

    private boolean esConsultaPrediccionPrecios(String normalizado) {
        return normalizado.contains("prediccion")
                || normalizado.contains("estimado")
                || normalizado.contains("tendencia")
                || (normalizado.contains("precio") && normalizado.contains("hoy"));
    }

    private BigDecimal extraerPrecioMaximo(String normalizado) {
        Matcher matcher = PATRON_PRECIO_MAX.matcher(normalizado);
        if (!matcher.find()) {
            return null;
        }
        String limpio = matcher.group(1).replace(".", "").replace(",", "");
        try {
            return new BigDecimal(limpio);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Categoria detectarCategoria(String normalizado) {
        List<Categoria> categorias = categoriaRepository.findByActivaTrueOrderByNombreAsc();
        for (Categoria cat : categorias) {
            String[] palabras = normalizar(cat.getNombre()).split("\\s+");
            for (String palabra : palabras) {
                if (palabra.length() >= 4 && normalizado.contains(palabra)) {
                    return cat;
                }
            }
        }
        return null;
    }

    private String detectarRegion(String normalizado, List<Producto> disponibles) {
        for (Producto p : disponibles) {
            String depto = normalizar(p.getDepartamento());
            if (!depto.isEmpty() && normalizado.contains(depto)) {
                return depto;
            }
            String muni = normalizar(p.getMunicipio());
            if (!muni.isEmpty() && normalizado.contains(muni)) {
                return muni;
            }
        }
        return null;
    }

    private List<String> extraerPalabrasClave(String normalizado) {
        String sinNumeros = normalizado.replaceAll("[^a-z\\s]", " ");
        List<String> tokens = List.of(sinNumeros.trim().split("\\s+"));
        return tokens.stream()
                .filter(t -> t.length() >= 3)
                .filter(t -> !STOP_WORDS.contains(t))
                .filter(t -> !esPalabraDeCategoriaORegion(t))
                .toList();
    }

    private boolean esPalabraDeCategoriaORegion(String token) {
        for (Categoria cat : categoriaRepository.findByActivaTrueOrderByNombreAsc()) {
            if (normalizar(cat.getNombre()).contains(token)) {
                return true;
            }
        }
        return false;
    }

    private boolean coincidePalabraClave(Producto p, List<String> palabrasClave) {
        String texto = normalizar(p.getNombre() + " " + p.getDescripcion());
        for (String kw : palabrasClave) {
            if (texto.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private String normalizar(String input) {
        if (input == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim();
    }
}
