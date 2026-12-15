package com.agromarket.controllers;

import com.agromarket.dto.ProductoForm;
import com.agromarket.entities.Producto;
import com.agromarket.services.CloudinaryService;
import com.agromarket.services.ProductoService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del panel del productor para gestionar sus publicaciones agrícolas.
 */
@Controller
@RequestMapping("/productor/productos")
public class ProductorProductoController {

    private final ProductoService productoService;
    private final CloudinaryService cloudinaryService;

    public ProductorProductoController(ProductoService productoService, CloudinaryService cloudinaryService) {
        this.productoService = productoService;
        this.cloudinaryService = cloudinaryService;
    }

    @GetMapping
    public String listar(Principal principal, Model model) {
        List<Producto> productos = productoService.listarPorProductor(principal.getName());
        model.addAttribute("productos", productos);
        return "productor/productos";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(Model model) {
        if (!model.containsAttribute("productoForm")) {
            model.addAttribute("productoForm", new ProductoForm());
        }
        cargarDatosFormulario(model, false, null);
        return "productor/producto-form";
    }

    @PostMapping
    public String crear(
            @Valid @ModelAttribute("productoForm") ProductoForm form,
            BindingResult bindingResult,
            @RequestParam(value = "imagenes", required = false) List<MultipartFile> imagenes,
            Principal principal,
            Model model) {
        if (bindingResult.hasErrors()) {
            cargarDatosFormulario(model, false, null);
            return "productor/producto-form";
        }

        try {
            productoService.crear(principal.getName(), form, imagenes);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("errorProducto", ex.getMessage());
            cargarDatosFormulario(model, false, null);
            return "productor/producto-form";
        }

        return "redirect:/productor/productos?creado";
    }

    @GetMapping("/{id}/editar")
    public String mostrarFormularioEditar(@PathVariable Long id, Principal principal, Model model) {
        Producto producto = productoService.buscarPropio(id, principal.getName());
        model.addAttribute("productoForm", productoService.cargarFormulario(producto));
        cargarDatosFormulario(model, true, producto);
        return "productor/producto-form";
    }

    @PostMapping("/{id}/editar")
    public String actualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("productoForm") ProductoForm form,
            BindingResult bindingResult,
            @RequestParam(value = "imagenes", required = false) List<MultipartFile> imagenes,
            Principal principal,
            Model model) {
        Producto producto = productoService.buscarPropio(id, principal.getName());
        if (bindingResult.hasErrors()) {
            cargarDatosFormulario(model, true, producto);
            return "productor/producto-form";
        }

        try {
            productoService.actualizar(id, principal.getName(), form, imagenes);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("errorProducto", ex.getMessage());
            cargarDatosFormulario(model, true, producto);
            return "productor/producto-form";
        }

        return "redirect:/productor/productos?actualizado";
    }

    @PostMapping("/{id}/agotado")
    public String marcarAgotado(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        productoService.marcarAgotado(id, principal.getName());
        redirectAttributes.addFlashAttribute("mensaje", "Producto marcado como agotado.");
        return "redirect:/productor/productos";
    }

    @PostMapping("/{id}/desactivar")
    public String desactivar(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        productoService.desactivar(id, principal.getName());
        redirectAttributes.addFlashAttribute("mensaje", "Publicación desactivada.");
        return "redirect:/productor/productos";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            productoService.eliminar(id, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Producto eliminado correctamente.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorProducto", ex.getMessage());
        }
        return "redirect:/productor/productos";
    }

    @PostMapping("/{id}/imagenes/{imagenId}/eliminar")
    public String eliminarImagen(
            @PathVariable Long id,
            @PathVariable Long imagenId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        productoService.eliminarImagen(id, imagenId, principal.getName());
        redirectAttributes.addFlashAttribute("mensaje", "Imagen eliminada.");
        return "redirect:/productor/productos/" + id + "/editar";
    }

    private void cargarDatosFormulario(Model model, boolean esEdicion, Producto producto) {
        model.addAttribute("esEdicion", esEdicion);
        model.addAttribute("producto", producto);
        model.addAttribute("categorias", productoService.listarCategoriasActivas());
        model.addAttribute("cloudinaryConfigurado", cloudinaryService.isConfigured());
    }
}
