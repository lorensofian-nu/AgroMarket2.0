package com.agromarket.controllers;

import com.agromarket.services.ProductoService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador principal para la página de inicio de Agromarket.
 */
@Controller
public class HomeController {

    private final ProductoService productoService;

    public HomeController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("titulo", "Agromarket");
        model.addAttribute("subtitulo", "Conectando el campo con nuevas oportunidades");
        model.addAttribute("destacados", productoService.buscarCatalogo(
                null,
                null,
                null,
                null,
                PageRequest.of(0, 4, Sort.by(Sort.Direction.DESC, "fechaCreacion"))).getContent());
        return "index";
    }
}
