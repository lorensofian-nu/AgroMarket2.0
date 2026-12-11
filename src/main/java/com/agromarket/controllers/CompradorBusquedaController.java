package com.agromarket.controllers;

import com.agromarket.dto.BusquedaCompraForm;
import com.agromarket.entities.BusquedaCompra;
import com.agromarket.services.BusquedaCompraService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Permite al comprador publicar qué necesita para que los productores reciban la oportunidad.
 */
@Controller
@RequestMapping("/comprador/busquedas")
public class CompradorBusquedaController {

    private final BusquedaCompraService busquedaService;

    public CompradorBusquedaController(BusquedaCompraService busquedaService) {
        this.busquedaService = busquedaService;
    }

    @GetMapping
    public String listar(Principal principal, Model model) {
        model.addAttribute("busquedaForm", new BusquedaCompraForm());
        return mostrar(principal, model);
    }

    @PostMapping
    public String publicar(
            @Valid @ModelAttribute("busquedaForm") BusquedaCompraForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return mostrar(principal, model);
        }
        try {
            BusquedaCompra busqueda = busquedaService.publicar(principal.getName(), form);
            int avisados = busqueda.getProductoresAvisados();
            redirectAttributes.addFlashAttribute("mensaje", avisados == 0
                    ? "Búsqueda publicada. Por ahora ningún productor tiene ese producto disponible."
                    : "Búsqueda publicada. Productores avisados: " + avisados + ".");
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return mostrar(principal, model);
        }
        return "redirect:/comprador/busquedas";
    }

    @PostMapping("/{id}/cerrar")
    public String cerrar(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            busquedaService.cerrar(id, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Búsqueda cerrada.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/comprador/busquedas";
    }

    private String mostrar(Principal principal, Model model) {
        model.addAttribute("busquedas", busquedaService.listar(principal.getName()));
        return "comprador/busquedas";
    }
}
