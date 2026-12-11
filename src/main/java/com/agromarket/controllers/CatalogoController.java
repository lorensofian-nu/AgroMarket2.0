package com.agromarket.controllers;

import com.agromarket.dto.ResenaForm;
import com.agromarket.dto.SolicitudForm;
import com.agromarket.entities.Producto;
import com.agromarket.services.ProductoService;
import com.agromarket.services.ResenaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controlador público para explorar el catálogo agrícola y consultar detalles de productos.
 */
@Controller
@RequestMapping("/catalogo")
public class CatalogoController {

    private static final int TAMANO_PAGINA = 12;

    private final ProductoService productoService;
    private final ResenaService resenaService;

    public CatalogoController(ProductoService productoService, ResenaService resenaService) {
        this.productoService = productoService;
        this.resenaService = resenaService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) String departamento,
            @RequestParam(required = false) String municipio,
            @RequestParam(defaultValue = "recientes") String orden,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        Sort sort = switch (orden) {
            case "precio_asc" -> Sort.by(Sort.Direction.ASC, "precio");
            case "precio_desc" -> Sort.by(Sort.Direction.DESC, "precio");
            default -> Sort.by(Sort.Direction.DESC, "fechaCreacion");
        };
        PageRequest pageable = PageRequest.of(Math.max(page, 0), TAMANO_PAGINA, sort);

        Page<Producto> productosPage = productoService.buscarCatalogo(
                nombre, categoriaId, departamento, municipio, pageable);

        model.addAttribute("productosPage", productosPage);
        model.addAttribute("categorias", productoService.listarCategoriasActivas());
        model.addAttribute("nombre", nombre);
        model.addAttribute("categoriaId", categoriaId);
        model.addAttribute("departamento", departamento);
        model.addAttribute("municipio", municipio);
        model.addAttribute("orden", orden);
        return "catalogo/index";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        try {
            Producto producto = productoService.buscarDetallePublico(id);
            Long productorId = producto.getProductor().getId();

            model.addAttribute("producto", producto);
            model.addAttribute("resenas", resenaService.listarPorProducto(id));
            model.addAttribute("promedioProducto", resenaService.obtenerPromedioProducto(id));
            model.addAttribute("totalResenasProducto", resenaService.contarResenasProducto(id));
            model.addAttribute("promedioProductor", resenaService.obtenerPromedioProductor(productorId));
            model.addAttribute("totalResenasProductor", resenaService.contarResenasProductor(productorId));

            SolicitudForm solicitudForm = new SolicitudForm();
            solicitudForm.setProductoId(id);
            solicitudForm.setCantidadSolicitada(1);
            model.addAttribute("solicitudForm", solicitudForm);

            ResenaForm resenaForm = new ResenaForm();
            resenaForm.setProductoId(id);
            resenaForm.setCalificacion(5);
            model.addAttribute("resenaForm", resenaForm);

            return "catalogo/detalle";
        } catch (IllegalArgumentException ex) {
            return "redirect:/catalogo?noDisponible";
        }
    }
}