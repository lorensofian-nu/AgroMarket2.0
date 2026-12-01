package com.agromarket.controllers;

import com.agromarket.dto.ResenaForm;
import com.agromarket.services.ResenaService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador para que los compradores publiquen reseñas básicas sobre productos.
 */
@Controller
@RequestMapping("/comprador/resenas")
public class ResenaController {

    private final ResenaService resenaService;

    public ResenaController(ResenaService resenaService) {
        this.resenaService = resenaService;
    }

    @PostMapping
    public String crear(
            @Valid @ModelAttribute("resenaForm") ResenaForm form,
            BindingResult bindingResult,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorResena", "Ingresa una calificación (1 a 5) y un comentario válido.");
            return "redirect:/catalogo/" + form.getProductoId();
        }

        try {
            resenaService.crear(principal.getName(), form);
            redirectAttributes.addFlashAttribute("exitoResena", "Tu reseña fue publicada.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorResena", ex.getMessage());
        }

        return "redirect:/catalogo/" + form.getProductoId();
    }
}
