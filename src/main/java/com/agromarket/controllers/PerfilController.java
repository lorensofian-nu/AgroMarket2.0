package com.agromarket.controllers;

import com.agromarket.dto.PerfilForm;
import com.agromarket.entities.Usuario;
import com.agromarket.services.UsuarioService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controlador para consultar y editar el perfil del usuario autenticado.
 */
@Controller
@RequestMapping("/perfil")
public class PerfilController {

    private final UsuarioService usuarioService;

    public PerfilController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String verPerfil(Principal principal, Model model) {
        Usuario usuario = usuarioService.buscarPorCorreo(principal.getName());
        model.addAttribute("usuario", usuario);
        model.addAttribute("perfilForm", usuarioService.cargarPerfilForm(usuario));
        return "perfil/index";
    }

    @PostMapping
    public String actualizarPerfil(
            @Valid @ModelAttribute("perfilForm") PerfilForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model) {
        Usuario usuario = usuarioService.buscarPorCorreo(principal.getName());
        if (bindingResult.hasErrors()) {
            model.addAttribute("usuario", usuario);
            return "perfil/index";
        }

        usuarioService.actualizarPerfil(principal.getName(), form);
        return "redirect:/perfil?actualizado";
    }
}
