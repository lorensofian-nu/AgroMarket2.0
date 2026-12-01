package com.agromarket.controllers;

import com.agromarket.dto.SolicitudForm;
import com.agromarket.services.SolicitudService;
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
 * Controlador del panel del comprador para enviar y consultar sus solicitudes comerciales.
 */
@Controller
@RequestMapping("/comprador/solicitudes")
public class CompradorSolicitudController {

    private final SolicitudService solicitudService;

    public CompradorSolicitudController(SolicitudService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @GetMapping
    public String listar(Principal principal, Model model) {
        model.addAttribute("solicitudes", solicitudService.listarPorComprador(principal.getName()));
        return "comprador/solicitudes";
    }

    @PostMapping
    public String crear(
            @Valid @ModelAttribute("solicitudForm") SolicitudForm form,
            BindingResult bindingResult,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorSolicitud", "Verifica la cantidad y los datos de tu solicitud.");
            return "redirect:/catalogo/" + form.getProductoId();
        }

        try {
            solicitudService.crear(principal.getName(), form);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorSolicitud", ex.getMessage());
            return "redirect:/catalogo/" + form.getProductoId();
        }

        return "redirect:/comprador/solicitudes?enviada";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            solicitudService.cancelar(id, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Solicitud cancelada.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/comprador/solicitudes";
    }
}
