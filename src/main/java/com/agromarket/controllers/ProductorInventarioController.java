package com.agromarket.controllers;

import com.agromarket.dto.MovimientoInventarioForm;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.Producto;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.services.InventarioService;
import com.agromarket.services.ProductoService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Set;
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
 * Controlador del módulo de inventario agrícola del productor organizado por subpaneles.
 */
@Controller
@RequestMapping("/productor/inventario")
public class ProductorInventarioController {

    private static final Set<String> PANELES_VALIDOS = Set.of("resumen", "existencias", "movimiento", "historial");

    private final InventarioService inventarioService;
    private final ProductoService productoService;

    public ProductorInventarioController(
            InventarioService inventarioService,
            ProductoService productoService) {
        this.inventarioService = inventarioService;
        this.productoService = productoService;
    }

    @GetMapping
    public String verInventario(
            @RequestParam(defaultValue = "resumen") String panel,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) String nivelStock,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Long productoId,
            @RequestParam(required = false) TipoMovimientoInventario tipoMovimiento,
            Principal principal,
            Model model) {
        String panelActivo = normalizarPanel(panel);
        if (!model.containsAttribute("movimientoForm")) {
            MovimientoInventarioForm form = new MovimientoInventarioForm();
            form.setProductoId(productoId);
            model.addAttribute("movimientoForm", form);
        }
        cargarModeloInventario(
                model, principal.getName(), panelActivo,
                categoriaId, nivelStock, busqueda, productoId, tipoMovimiento);
        return "productor/inventario";
    }

    @PostMapping("/movimientos")
    public String registrarMovimiento(
            @Valid @ModelAttribute("movimientoForm") MovimientoInventarioForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            cargarModeloInventario(model, principal.getName(), "movimiento", null, null, null, null, null);
            return "productor/inventario";
        }

        try {
            inventarioService.registrarMovimiento(principal.getName(), form);
            redirectAttributes.addFlashAttribute("mensaje", "Movimiento registrado y existencias actualizadas.");
            return "redirect:/productor/inventario?panel=historial";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMovimiento", ex.getMessage());
            cargarModeloInventario(model, principal.getName(), "movimiento", null, null, null, null, null);
            return "productor/inventario";
        }
    }

    @PostMapping("/{productoId}/stock-minimo")
    public String actualizarStockMinimo(
            @PathVariable Long productoId,
            @RequestParam Integer stockMinimo,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            inventarioService.actualizarStockMinimo(productoId, principal.getName(), stockMinimo);
            redirectAttributes.addFlashAttribute("mensaje", "Stock mínimo actualizado.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorInventario", ex.getMessage());
        }
        return "redirect:/productor/inventario?panel=existencias";
    }

    private void cargarModeloInventario(
            Model model,
            String correoProductor,
            String panelActivo,
            Long categoriaId,
            String nivelStock,
            String busqueda,
            Long productoId,
            TipoMovimientoInventario tipoMovimiento) {
        List<Producto> todosProductos = inventarioService.listarProductosProductor(correoProductor);
        List<Producto> productosFiltrados = inventarioService.filtrarInventario(
                todosProductos, categoriaId, nivelStock, busqueda);
        List<Producto> alertasStock = todosProductos.stream()
                .filter(p -> p.isStockBajo()
                        || p.getCantidadDisponible() == 0
                        || p.getEstado() == EstadoProducto.AGOTADO)
                .toList();

        model.addAttribute("panelActivo", panelActivo);
        model.addAttribute("todosProductos", todosProductos);
        model.addAttribute("productos", productosFiltrados);
        model.addAttribute("alertasStock", alertasStock);
        model.addAttribute("resumen", inventarioService.obtenerResumen(correoProductor, todosProductos));
        model.addAttribute("movimientos", inventarioService.listarMovimientos(correoProductor, productoId, tipoMovimiento));
        model.addAttribute("categorias", productoService.listarCategoriasActivas());
        model.addAttribute("tiposMovimiento", TipoMovimientoInventario.values());
        model.addAttribute("categoriaId", categoriaId);
        model.addAttribute("nivelStock", nivelStock);
        model.addAttribute("busqueda", busqueda);
        model.addAttribute("productoId", productoId);
        model.addAttribute("tipoMovimiento", tipoMovimiento);
    }

    private String normalizarPanel(String panel) {
        if (panel != null && PANELES_VALIDOS.contains(panel)) {
            return panel;
        }
        return "resumen";
    }
}
