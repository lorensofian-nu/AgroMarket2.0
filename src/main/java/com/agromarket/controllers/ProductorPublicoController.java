package com.agromarket.controllers;

import com.agromarket.services.ProductoService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controlador público para consultar el perfil comercial y catálogo de un productor.
 */
@Controller
@RequestMapping("/productores")
public class ProductorPublicoController {

    private final ProductoService productoService;

    public ProductorPublicoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/{id}")
    public String verPerfil(@PathVariable Long id, Principal principal, Model model) {
        try {
            ProductoService.PerfilPublicoProductor perfil = productoService.obtenerPerfilPublicoProductor(id);
            model.addAttribute("productor", perfil.productor());
            model.addAttribute("productos", perfil.productos());
            model.addAttribute("esPropio", principal != null
                    && principal.getName().equalsIgnoreCase(perfil.productor().getCorreo()));
            return "productor/publico";
        } catch (IllegalArgumentException ex) {
            return "redirect:/catalogo";
        }
    }
}
