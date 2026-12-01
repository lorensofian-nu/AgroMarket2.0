package com.agromarket.controllers;

import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.services.SolicitudService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del panel del productor para consultar y responder solicitudes recibidas.
 */
@Controller
@RequestMapping("/productor/solicitudes")
public class ProductorSolicitudController {

    private final SolicitudService solicitudService;

    public ProductorSolicitudController(SolicitudService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @GetMapping
    public String listar(Principal principal, Model model) {
        model.addAttribute("solicitudes", solicitudService.listarPorProductor(principal.getName()));
        return "productor/solicitudes";
    }

    @PostMapping("/{id}/responder")
    public String responder(
            @PathVariable Long id,
            @RequestParam EstadoSolicitud estado,
            @RequestParam(required = false) String respuestaProductor,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            solicitudService.responder(id, principal.getName(), estado, respuestaProductor);
            redirectAttributes.addFlashAttribute("mensaje", "Solicitud actualizada a " + estado.name() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/productor/solicitudes";
    }
}
