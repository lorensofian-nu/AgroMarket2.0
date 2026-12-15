package com.agromarket.controllers;

import com.agromarket.dto.EstadisticasHistorialDTO;
import com.agromarket.dto.HistorialPrecioForm;
import com.agromarket.dto.PrediccionResultadoDTO;
import com.agromarket.dto.PrediccionSolicitudForm;
import com.agromarket.dto.PuntoPrecioDTO;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.HistorialPrecio;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.services.HistorialPrecioService;
import com.agromarket.services.PrediccionPrecioService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador MVC para consulta de historial de precios y generación de predicciones orientativas.
 */
@Controller
@RequestMapping("/predicciones")
public class PrediccionPrecioController {

    private final PrediccionPrecioService prediccionPrecioService;
    private final HistorialPrecioService historialPrecioService;
    private final ProductoRepository productoRepository;

    public PrediccionPrecioController(
            PrediccionPrecioService prediccionPrecioService,
            HistorialPrecioService historialPrecioService,
            ProductoRepository productoRepository) {
        this.prediccionPrecioService = prediccionPrecioService;
        this.historialPrecioService = historialPrecioService;
        this.productoRepository = productoRepository;
    }

    @GetMapping
    public String index(Model model) {
        cargarModeloPrincipal(model);
        if (!model.containsAttribute("prediccionForm")) {
            model.addAttribute("prediccionForm", new PrediccionSolicitudForm());
        }
        if (!model.containsAttribute("historialForm")) {
            HistorialPrecioForm historialForm = new HistorialPrecioForm();
            historialForm.setFechaPrecio(LocalDate.now());
            model.addAttribute("historialForm", historialForm);
        }
        return "prediccion/index";
    }

    @GetMapping("/productos")
    @ResponseBody
    public List<ProductoResumen> productosDisponibles() {
        return productoRepository.findByEstadoOrderByFechaCreacionDesc(EstadoProducto.DISPONIBLE).stream()
                .map(p -> new ProductoResumen(p.getId(), p.getNombre(), p.getDepartamento(), p.getUnidadVenta()))
                .toList();
    }

    @GetMapping("/historial")
    public String historial(
            @RequestParam(required = false) Long productoId,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String unidadMedida,
            Model model) {
        List<HistorialPrecio> registros = historialPrecioService.consultarHistorial(productoId, region, unidadMedida);
        cargarModeloPrincipal(model);
        model.addAttribute("registrosHistorial", registros);
        model.addAttribute("filtroProductoId", productoId);
        model.addAttribute("filtroRegion", region);
        model.addAttribute("filtroUnidad", unidadMedida);
        if (!model.containsAttribute("prediccionForm")) {
            model.addAttribute("prediccionForm", new PrediccionSolicitudForm());
        }
        if (!model.containsAttribute("historialForm")) {
            HistorialPrecioForm historialForm = new HistorialPrecioForm();
            historialForm.setFechaPrecio(LocalDate.now());
            model.addAttribute("historialForm", historialForm);
        }
        return "prediccion/index";
    }

    @PostMapping("/historial")
    public String registrarHistorial(
            @Valid @ModelAttribute("historialForm") HistorialPrecioForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            cargarModeloPrincipal(model);
            model.addAttribute("prediccionForm", new PrediccionSolicitudForm());
            model.addAttribute("errorHistorial", "Verifica los datos del registro histórico.");
            return "prediccion/index";
        }

        try {
            historialPrecioService.registrar(form);
            redirectAttributes.addFlashAttribute("mensajeHistorial", "Registro histórico guardado correctamente.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorHistorial", ex.getMessage());
        }
        return "redirect:/predicciones";
    }

    @PostMapping("/generar")
    public String generar(
            @Valid @ModelAttribute("prediccionForm") PrediccionSolicitudForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            cargarModeloPrincipal(model);
            HistorialPrecioForm historialForm = new HistorialPrecioForm();
            historialForm.setFechaPrecio(LocalDate.now());
            model.addAttribute("historialForm", historialForm);
            model.addAttribute("errorPrediccion", "Selecciona producto, región, unidad de medida y horizonte.");
            return "prediccion/index";
        }

        try {
            PrediccionResultadoDTO resultado = prediccionPrecioService.generarPrediccion(form);
            return "redirect:/predicciones/resultado/" + resultado.prediccion().getId();
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorPrediccion", ex.getMessage());
            redirectAttributes.addFlashAttribute("prediccionForm", form);
            return "redirect:/predicciones";
        }
    }

    @GetMapping("/resultado/{id}")
    public String resultado(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            PrediccionResultadoDTO resultado = prediccionPrecioService.obtenerResultado(id);
            model.addAttribute("resultado", resultado);
            model.addAttribute("puntosGrafica", resultado.historial().stream()
                    .map(h -> new PuntoPrecioDTO(h.getFechaPrecio().toString(), h.getPrecio()))
                    .toList());
            return "prediccion/resultado";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorPrediccion", ex.getMessage());
            return "redirect:/predicciones";
        }
    }

    @GetMapping("/comparar")
    public String comparar(
            @RequestParam Long productoId,
            @RequestParam String region,
            @RequestParam String unidadMedida,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            List<HistorialPrecio> serie = historialPrecioService.obtenerSerieComparable(productoId, region, unidadMedida);
            EstadisticasHistorialDTO estadisticas = historialPrecioService.calcularEstadisticas(serie);
            cargarModeloPrincipal(model);
            model.addAttribute("serieComparable", serie);
            model.addAttribute("estadisticasComparacion", estadisticas);
            model.addAttribute("comparacionRegion", region);
            model.addAttribute("comparacionUnidad", unidadMedida);
            model.addAttribute("prediccionForm", new PrediccionSolicitudForm());
            HistorialPrecioForm historialForm = new HistorialPrecioForm();
            historialForm.setFechaPrecio(LocalDate.now());
            model.addAttribute("historialForm", historialForm);
            return "prediccion/index";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorPrediccion", ex.getMessage());
            return "redirect:/predicciones";
        }
    }

    private void cargarModeloPrincipal(Model model) {
        List<Producto> productos = productoRepository.findByEstadoOrderByFechaCreacionDesc(EstadoProducto.DISPONIBLE);
        model.addAttribute("productos", productos);
        model.addAttribute("regiones", historialPrecioService.listarRegionesDisponibles());
        model.addAttribute("unidades", historialPrecioService.listarUnidadesDisponibles());
        model.addAttribute("prediccionesRecientes", prediccionPrecioService.listarRecientes());
        model.addAttribute("resumenDelDia", prediccionPrecioService.listarResumenDelDia());
        model.addAttribute("fechaHoy", LocalDate.now());
    }

    public record ProductoResumen(Long id, String nombre, String departamento, String unidadVenta) {
    }
}
