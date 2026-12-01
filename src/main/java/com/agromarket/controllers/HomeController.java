package com.agromarket.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador principal para la página de inicio de Agromarket.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("titulo", "Agromarket");
        model.addAttribute("subtitulo", "Conectando el campo con nuevas oportunidades");
        return "index";
    }
}
