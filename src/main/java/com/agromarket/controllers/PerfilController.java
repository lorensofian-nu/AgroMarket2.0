package com.agromarket.controllers;

import com.agromarket.dto.CambiarPasswordForm;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
        if (!model.containsAttribute("cambiarPasswordForm")) {
            model.addAttribute("cambiarPasswordForm", new CambiarPasswordForm());
        }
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
            model.addAttribute("cambiarPasswordForm", new CambiarPasswordForm());
            return "perfil/index";
        }

        usuarioService.actualizarPerfil(principal.getName(), form);
        return "redirect:/perfil?actualizado";
    }

    @PostMapping("/foto")
    public String actualizarFoto(
            @RequestParam("foto") MultipartFile foto,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            usuarioService.actualizarFotoPerfil(principal.getName(), foto);
            redirectAttributes.addFlashAttribute("mensajeFoto", "Tu foto de perfil se actualizó correctamente.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorFoto", ex.getMessage());
        }
        return "redirect:/perfil";
    }

    @PostMapping("/foto/eliminar")
    public String eliminarFoto(Principal principal, RedirectAttributes redirectAttributes) {
        usuarioService.eliminarFotoPerfil(principal.getName());
        redirectAttributes.addFlashAttribute("mensajeFoto", "Tu foto de perfil se eliminó.");
        return "redirect:/perfil";
    }

    @PostMapping("/password")
    public String cambiarPassword(
            @Valid @ModelAttribute("cambiarPasswordForm") CambiarPasswordForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioService.buscarPorCorreo(principal.getName());
        if (bindingResult.hasErrors()) {
            model.addAttribute("usuario", usuario);
            model.addAttribute("perfilForm", usuarioService.cargarPerfilForm(usuario));
            return "perfil/index";
        }

        try {
            usuarioService.cambiarPassword(principal.getName(), form);
            redirectAttributes.addFlashAttribute("mensajePassword", "Tu contraseña se actualizó correctamente.");
            return "redirect:/perfil";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("usuario", usuario);
            model.addAttribute("perfilForm", usuarioService.cargarPerfilForm(usuario));
            model.addAttribute("errorPassword", ex.getMessage());
            return "perfil/index";
        }
    }
}
