package com.agromarket.controllers;

import com.agromarket.dto.RegistroForm;
import com.agromarket.services.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Controlador para registro público e inicio de sesión.
 */
@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {
        if (!model.containsAttribute("registroForm")) {
            model.addAttribute("registroForm", new RegistroForm());
        }
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String registrar(
            @Valid @ModelAttribute("registroForm") RegistroForm form,
            BindingResult bindingResult,
            Model model) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmarPassword())) {
            bindingResult.rejectValue("confirmarPassword", "error.confirmarPassword", "Las contraseñas no coinciden.");
        }
        if (!form.isRolComprador() && !form.isRolProductor()) {
            bindingResult.reject("error.roles", "Debes seleccionar al menos un rol (Comprador o Productor).");
        }
        if (bindingResult.hasErrors()) {
            return "auth/registro";
        }

        try {
            usuarioService.registrar(form);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorRegistro", ex.getMessage());
            return "auth/registro";
        }

        return "redirect:/login?registrado";
    }
}
