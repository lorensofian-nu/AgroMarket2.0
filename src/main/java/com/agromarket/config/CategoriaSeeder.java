package com.agromarket.config;

import com.agromarket.entities.Categoria;
import com.agromarket.repositories.CategoriaRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Carga inicial de categorías agrícolas básicas cuando la tabla está vacía.
 */
@Component
@Order(1)
public class CategoriaSeeder implements CommandLineRunner {

    private final CategoriaRepository categoriaRepository;

    public CategoriaSeeder(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    public void run(String... args) {
        if (categoriaRepository.count() > 0) {
            return;
        }
        categoriaRepository.saveAll(List.of(
                new Categoria("Frutas", "Frutas frescas de cosecha nacional."),
                new Categoria("Verduras y hortalizas", "Verduras, hortalizas y legumbres frescas."),
                new Categoria("Tubérculos y raíces", "Papa, yuca, arracacha, ñame y similares."),
                new Categoria("Granos y cereales", "Fríjol, maíz, arroz, lenteja y otros granos."),
                new Categoria("Café y cacao", "Granos seleccionados de café y cacao."),
                new Categoria("Lácteos y derivados", "Leche fresca, quesos y derivados artesanales.")
        ));
    }
}
