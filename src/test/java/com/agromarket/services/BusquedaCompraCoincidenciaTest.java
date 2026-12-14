package com.agromarket.services;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BusquedaCompraCoincidenciaTest {

    @ParameterizedTest
    @CsvSource({
            "papa, Papa pastusa seleccionada, true",
            "PAPAS, Papa pastusa seleccionada, true",
            "cafe, Café pergamino especial, true",
            "tomates, Tomate chonto, true",
            "frijol, Fríjoles rojos, true",
            "aguac, Aguacate Hass, true",
            "tomate, Tomates chonto, true",
            "tomate, Tomate cherry, true",
            "papa, Papaya madura, false",
            "papa criolla, Papa pastusa seleccionada, false",
            "de, Aguacate Hass de exportación, false"
    })
    void comparaNombresSinTildesNiPlurales(String buscado, String publicado, boolean esperado) {
        assertEquals(esperado, BusquedaCompraService.coincideNombre(buscado, publicado));
    }
}
