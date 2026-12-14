package com.agromarket.controllers;

import com.agromarket.entities.Alerta;
import com.agromarket.services.AlertaService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Centro de alertas comerciales del usuario autenticado.
 */
@Controller
@RequestMapping("/alertas")
public class AlertaController {

    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping
    public String listar(Principal principal, Model model) {
        model.addAttribute("alertas", alertaService.listar(principal.getName()));
        return "alertas/index";
    }

    @PostMapping("/{id}/abrir")
    public String abrir(@PathVariable Long id, Principal principal) {
        Alerta alerta = alertaService.marcarLeida(id, principal.getName());
        String enlace = alerta.getEnlace();
        if (enlace == null || !enlace.startsWith("/") || enlace.startsWith("//")) {
            enlace = "/alertas";
        }
        return "redirect:" + enlace;
    }

    @PostMapping("/leer-todas")
    public String leerTodas(Principal principal) {
        alertaService.marcarTodasLeidas(principal.getName());
        return "redirect:/alertas";
    }
}
