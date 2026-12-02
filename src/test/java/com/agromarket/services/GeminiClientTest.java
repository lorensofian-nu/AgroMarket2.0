package com.agromarket.services;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiClientTest {

    @Test
    void enviaKeyYParseaRespuestaDeGemini() throws Exception {
        AtomicReference<String> uriRecibida = new AtomicReference<>();
        AtomicReference<String> bodyRecibido = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1beta/models/gemini-3.5-flash-lite:generateContent", exchange -> {
            uriRecibida.set(exchange.getRequestURI().toString());
            bodyRecibido.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String json = """
                    {
                      "candidates": [
                        {
                          "content": {
                            "role": "model",
                            "parts": [
                              { "text": "Te recomiendo el Mango dulce en Espinal, Tolima." }
                            ]
                          }
                        }
                      ]
                    }
                    """;
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        try {
            String baseUrl = "http://localhost:" + server.getAddress().getPort();
            GeminiClient client = new GeminiClient(baseUrl, "test-gemini-key", "gemini-3.5-flash-lite");
            assertTrue(client.isConfigured());

            String respuesta = client.generarRespuesta("Contexto AgroMarket", "¿Qué me recomiendas?");
            assertEquals("Te recomiendo el Mango dulce en Espinal, Tolima.", respuesta);
            assertTrue(uriRecibida.get().contains("key=test-gemini-key"));
            assertTrue(bodyRecibido.get().contains("Contexto AgroMarket"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fallaControladamenteCuandoNoEstaConfigurado() {
        GeminiClient client = new GeminiClient("https://generativelanguage.googleapis.com", "", "gemini-2.5-flash");
        assertFalse(client.isConfigured());
        assertThrows(IllegalStateException.class, () -> client.generarRespuesta("sys", "hola"));
    }
}
