package com.agromarket.controllers;

import com.agromarket.dto.ProductoForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.services.ProductoService;
import com.agromarket.services.UsuarioService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void catalogoMuestraSoloAprobadosYDisponiblesYPermiteFiltrar() throws Exception {
        RegistroForm reg = new RegistroForm();
        reg.setNombre("Mateo Campo");
        reg.setCorreo("mateo@agromarket.test");
        reg.setPassword("clave123");
        reg.setConfirmarPassword("clave123");
        reg.setDepartamento("Huila");
        reg.setMunicipio("Pitalito");
        reg.setRolComprador(false);
        reg.setRolProductor(true);
        usuarioService.registrar(reg);

        List<Categoria> categorias = categoriaRepository.findByActivaTrueOrderByNombreAsc();
        Categoria cat1 = categorias.get(0);

        Producto disponible = productoService.crear(
                "mateo@agromarket.test",
                crearForm("Café Especial Huila", cat1.getId(), "Huila", "Pitalito"),
                List.of());
        productoService.aprobar(disponible.getId());

        Producto pendiente = productoService.crear(
                "mateo@agromarket.test",
                crearForm("Producto Pendiente Oculto", cat1.getId(), "Huila", "Garzón"),
                List.of());

        Producto agotado = productoService.crear(
                "mateo@agromarket.test",
                crearForm("Producto Agotado Oculto", cat1.getId(), "Huila", "Neiva"),
                List.of());
        productoService.aprobar(agotado.getId());
        productoService.marcarAgotado(agotado.getId(), "mateo@agromarket.test");

        mockMvc.perform(get("/catalogo"))
                .andExpect(status().isOk())
                .andExpect(view().name("catalogo/index"))
                .andExpect(content().string(containsString("Café Especial Huila")))
                .andExpect(content().string(not(containsString("Producto Pendiente Oculto"))))
                .andExpect(content().string(not(containsString("Producto Agotado Oculto"))));

        mockMvc.perform(get("/catalogo")
                        .param("nombre", "Café")
                        .param("categoriaId", String.valueOf(cat1.getId()))
                        .param("departamento", "Huila")
                        .param("municipio", "Pitalito"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Café Especial Huila")));

        mockMvc.perform(get("/catalogo/" + disponible.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("catalogo/detalle"))
                .andExpect(content().string(containsString("Mateo Campo")));

        mockMvc.perform(get("/catalogo/" + pendiente.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalogo?noDisponible"));

        mockMvc.perform(get("/catalogo").param("orden", "precio_asc"))
                .andExpect(status().isOk())
                .andExpect(view().name("catalogo/index"));

        mockMvc.perform(get("/catalogo").param("orden", "precio_desc"))
                .andExpect(status().isOk())
                .andExpect(view().name("catalogo/index"));

        mockMvc.perform(get("/productores/" + disponible.getProductor().getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("productor/publico"))
                .andExpect(content().string(containsString("Mateo Campo")))
                .andExpect(content().string(containsString("Café Especial Huila")))
                .andExpect(content().string(not(containsString("Producto Pendiente Oculto"))));

        mockMvc.perform(get("/productores/999999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalogo"));
    }

    private ProductoForm crearForm(String nombre, Long categoriaId, String depto, String municipio) {
        ProductoForm form = new ProductoForm();
        form.setNombre(nombre);
        form.setDescripcion("Producto agrícola de prueba.");
        form.setCategoriaId(categoriaId);
        form.setPrecio(new BigDecimal("18000"));
        form.setUnidadVenta("kg");
        form.setCantidadDisponible(30);
        form.setDepartamento(depto);
        form.setMunicipio(municipio);
        return form;
    }
}
