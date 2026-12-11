package com.agromarket.controllers;

import com.agromarket.dto.CategoriaForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Usuario;
import com.agromarket.services.AdminService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del panel administrativo con los 6 módulos aprobados.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final int TAMANO_PAGINA_ADMIN = 20;

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public String raiz() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("modulo", "dashboard");
        model.addAttribute("resumen", adminService.obtenerResumen());
        model.addAttribute("auditoria", adminService.listarAuditoriaReciente());
        return "admin/dashboard";
    }

    @GetMapping("/usuarios")
    public String usuarios(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                TAMANO_PAGINA_ADMIN,
                Sort.by(Sort.Direction.DESC, "fechaRegistro"));
        Page<Usuario> usuariosPage = adminService.listarUsuarios(q, pageable);
        model.addAttribute("modulo", "usuarios");
        model.addAttribute("q", q);
        model.addAttribute("usuariosPage", usuariosPage);
        model.addAttribute("usuarios", usuariosPage.getContent());
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/estado")
    public String cambiarEstadoUsuario(
            @PathVariable Long id,
            @RequestParam boolean activo,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            adminService.cambiarEstadoUsuario(id, activo, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", activo ? "Cuenta activada." : "Cuenta suspendida.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/productos")
    public String productos(
            @RequestParam(required = false) EstadoProducto estado,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                TAMANO_PAGINA_ADMIN,
                Sort.by(Sort.Direction.DESC, "fechaCreacion"));
        Page<Producto> productosPage = adminService.listarProductos(estado, pageable);
        model.addAttribute("modulo", "productos");
        model.addAttribute("estado", estado);
        model.addAttribute("estados", EstadoProducto.values());
        model.addAttribute("productosPage", productosPage);
        model.addAttribute("productos", productosPage.getContent());
        return "admin/productos";
    }

    @PostMapping("/productos/{id}/aprobar")
    public String aprobarProducto(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        adminService.aprobarProducto(id, principal.getName());
        redirectAttributes.addFlashAttribute("mensaje", "Producto aprobado.");
        return "redirect:/admin/productos";
    }

    @PostMapping("/productos/{id}/rechazar")
    public String rechazarProducto(
            @PathVariable Long id,
            @RequestParam String motivo,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            adminService.rechazarProducto(id, motivo, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Producto rechazado.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/productos";
    }

    @PostMapping("/productos/{id}/suspender")
    public String suspenderProducto(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        adminService.suspenderProducto(id, principal.getName());
        redirectAttributes.addFlashAttribute("mensaje", "Producto suspendido.");
        return "redirect:/admin/productos";
    }

    @GetMapping("/categorias")
    public String categorias(Model model) {
        model.addAttribute("modulo", "categorias");
        model.addAttribute("categorias", adminService.listarCategorias());
        model.addAttribute("conteoProductos", adminService.contarProductosPorCategoria());
        if (!model.containsAttribute("categoriaForm")) {
            model.addAttribute("categoriaForm", new CategoriaForm());
        }
        return "admin/categorias";
    }

    @PostMapping("/categorias")
    public String crearCategoria(
            @Valid @ModelAttribute("categoriaForm") CategoriaForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("modulo", "categorias");
            model.addAttribute("categorias", adminService.listarCategorias());
            model.addAttribute("conteoProductos", adminService.contarProductosPorCategoria());
            return "admin/categorias";
        }

        try {
            adminService.crearCategoria(form, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Categoría creada correctamente.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/categorias";
    }

    @GetMapping("/categorias/{id}/editar")
    public String mostrarEditarCategoria(@PathVariable Long id, Model model) {
        Categoria categoria = adminService.buscarCategoria(id);
        CategoriaForm form = new CategoriaForm();
        form.setNombre(categoria.getNombre());
        form.setDescripcion(categoria.getDescripcion());

        model.addAttribute("modulo", "categorias");
        model.addAttribute("categoria", categoria);
        model.addAttribute("categoriaForm", form);
        return "admin/categoria-editar";
    }

    @PostMapping("/categorias/{id}/editar")
    public String actualizarCategoria(
            @PathVariable Long id,
            @Valid @ModelAttribute("categoriaForm") CategoriaForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Categoria categoria = adminService.buscarCategoria(id);
        if (bindingResult.hasErrors()) {
            model.addAttribute("modulo", "categorias");
            model.addAttribute("categoria", categoria);
            return "admin/categoria-editar";
        }

        try {
            adminService.actualizarCategoria(id, form, principal.getName());
            redirectAttributes.addFlashAttribute("mensaje", "Categoría actualizada.");
        } catch (IllegalArgumentException ex) {
            model.addAttribute("modulo", "categorias");
            model.addAttribute("categoria", categoria);
            model.addAttribute("error", ex.getMessage());
            return "admin/categoria-editar";
        }
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/estado")
    public String cambiarEstadoCategoria(
            @PathVariable Long id,
            @RequestParam boolean activa,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        adminService.cambiarEstadoCategoria(id, activa, principal.getName());
        redirectAttributes.addFlashAttribute("mensaje", activa ? "Categoría activada." : "Categoría desactivada.");
        return "redirect:/admin/categorias";
    }

    @GetMapping("/solicitudes")
    public String solicitudes(Model model) {
        model.addAttribute("modulo", "solicitudes");
        model.addAttribute("solicitudes", adminService.listarSolicitudes());
        return "admin/solicitudes";
    }

    @GetMapping("/reportes")
    public String reportes(Model model) {
        model.addAttribute("modulo", "reportes");
        model.addAttribute("resumen", adminService.obtenerResumen());
        model.addAttribute("categorias", adminService.listarCategorias());
        model.addAttribute("conteoProductos", adminService.contarProductosPorCategoria());
        model.addAttribute("auditoria", adminService.listarAuditoriaReciente());
        return "admin/reportes";
    }
}
