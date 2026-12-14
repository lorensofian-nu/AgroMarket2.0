package com.agromarket.controllers;

import com.agromarket.dto.CicloForm;
import com.agromarket.dto.CostoForm;
import com.agromarket.dto.VentaForm;
import com.agromarket.entities.CategoriaCosto;
import com.agromarket.entities.CicloProduccion;
import com.agromarket.entities.CostoProduccion;
import com.agromarket.entities.TipoCosto;
import com.agromarket.entities.VentaCiclo;
import com.agromarket.services.CostosProduccionService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.security.Principal;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Ciclos de cosecha del productor: inversión, gastos de producción, costo por kg, ganancias y rentabilidad.
 */
@Controller
@RequestMapping("/productor/costos")
public class ProductorCostosController {

    private static final String VISTA_DETALLE = "productor/costos/detalle";
    private static final String VISTA_FORM_CICLO = "productor/costos/ciclo-form";

    private final CostosProduccionService costosService;

    public ProductorCostosController(CostosProduccionService costosService) {
        this.costosService = costosService;
    }

    @GetMapping
    public String listar(Principal principal, Model model) {
        CostosProduccionService.PanelCostos panel = costosService.obtenerPanel(principal.getName());
        model.addAttribute("ciclos", panel.ciclos());
        model.addAttribute("resumenGeneral", panel.resumenGeneral());
        return "productor/costos/index";
    }

    @GetMapping("/nuevo")
    public String nuevoCiclo(Principal principal, Model model) {
        model.addAttribute("cicloForm", new CicloForm());
        model.addAttribute("productos", costosService.listarProductosProductor(principal.getName()));
        return VISTA_FORM_CICLO;
    }

    @PostMapping
    public String crearCiclo(
            @Valid @ModelAttribute("cicloForm") CicloForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                CicloProduccion ciclo = costosService.crearCiclo(principal.getName(), form);
                redirectAttributes.addFlashAttribute("mensaje", "Ciclo de cosecha creado.");
                return "redirect:/productor/costos/" + ciclo.getId();
            } catch (IllegalArgumentException ex) {
                model.addAttribute("errorCostos", ex.getMessage());
            }
        }
        model.addAttribute("productos", costosService.listarProductosProductor(principal.getName()));
        return VISTA_FORM_CICLO;
    }

    @GetMapping("/{id}")
    public String verCiclo(@PathVariable Long id, Principal principal, Model model) {
        cargarDetalle(model, id, principal.getName());
        return VISTA_DETALLE;
    }

    @PostMapping("/{id}/costos")
    public String registrarCosto(
            @PathVariable Long id,
            @Valid @ModelAttribute("costoForm") CostoForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            cargarDetalle(model, id, principal.getName());
            return VISTA_DETALLE;
        }
        try {
            costosService.registrarCosto(id, principal.getName(), form);
            redirectAttributes.addFlashAttribute("mensaje",
                    form.getTipo() == TipoCosto.INVERSION ? "Inversión registrada." : "Gasto de producción registrado.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorCostos", ex.getMessage());
        }
        return redirectDetalle(id);
    }

    @PostMapping("/{id}/costos/{costoId}/eliminar")
    public String eliminarCosto(
            @PathVariable Long id,
            @PathVariable Long costoId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            costosService.eliminarCosto(id, costoId, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Costo eliminado.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorCostos", ex.getMessage());
        }
        return redirectDetalle(id);
    }

    @PostMapping("/{id}/ventas")
    public String registrarVenta(
            @PathVariable Long id,
            @Valid @ModelAttribute("ventaForm") VentaForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            cargarDetalle(model, id, principal.getName());
            return VISTA_DETALLE;
        }
        try {
            costosService.registrarVenta(id, principal.getName(), form);
            redirectAttributes.addFlashAttribute("mensaje", "Venta registrada.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorCostos", ex.getMessage());
        }
        return redirectDetalle(id);
    }

    @PostMapping("/{id}/ventas/{ventaId}/eliminar")
    public String eliminarVenta(
            @PathVariable Long id,
            @PathVariable Long ventaId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            costosService.eliminarVenta(id, ventaId, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Venta eliminada.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorCostos", ex.getMessage());
        }
        return redirectDetalle(id);
    }

    @PostMapping("/{id}/cosecha")
    public String actualizarCosecha(
            @PathVariable Long id,
            @RequestParam(required = false) BigDecimal kgCosechados,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            costosService.actualizarCosecha(id, principal.getName(), kgCosechados);
            redirectAttributes.addFlashAttribute("mensaje", "Kg cosechados actualizados.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorCostos", ex.getMessage());
        }
        return redirectDetalle(id);
    }

    @PostMapping("/{id}/cerrar")
    public String cerrarCiclo(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            costosService.cerrarCiclo(id, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Ciclo cerrado. Sus cifras quedan como histórico.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorCostos", ex.getMessage());
        }
        return redirectDetalle(id);
    }

    private void cargarDetalle(Model model, Long cicloId, String correoProductor) {
        CicloProduccion ciclo = costosService.obtenerCiclo(cicloId, correoProductor);
        List<CostoProduccion> costos = costosService.listarCostos(ciclo);
        List<VentaCiclo> ventas = costosService.listarVentas(ciclo);
        model.addAttribute("ciclo", ciclo);
        model.addAttribute("costos", costos);
        model.addAttribute("ventas", ventas);
        model.addAttribute("indicadores", costosService.calcularIndicadores(ciclo.getKgCosechados(), costos, ventas));
        model.addAttribute("desgloseCostos", costosService.calcularDesglose(costos));
        model.addAttribute("tiposCosto", TipoCosto.values());
        model.addAttribute("categoriasCosto", CategoriaCosto.values());
        if (!model.containsAttribute("costoForm")) {
            model.addAttribute("costoForm", new CostoForm());
        }
        if (!model.containsAttribute("ventaForm")) {
            model.addAttribute("ventaForm", new VentaForm());
        }
    }

    private String redirectDetalle(Long id) {
        return "redirect:/productor/costos/" + id;
    }
}
