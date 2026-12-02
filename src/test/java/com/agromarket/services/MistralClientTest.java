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

class MistralClientTest {

    @Test
    void enviaBearerYParseaRespuestaDeMistral() throws Exception {
        AtomicReference<String> authHeader = new AtomicReference<>();
        AtomicReference<String> bodyRecibido = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            authHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            bodyRecibido.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String json = """
                    {
                      "choices": [
                        {
                          "message": {
                            "role": "assistant",
                            "content": "Te recomiendo el Mango dulce en Espinal, Tolima."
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
            MistralClient client = new MistralClient(baseUrl, "test-secret-key", "mistral-small-latest");
            assertTrue(client.isConfigured());

            String respuesta = client.generarRespuesta("Contexto AgroMarket", "¿Qué me recomiendas?");
            assertEquals("Te recomiendo el Mango dulce en Espinal, Tolima.", respuesta);
            assertEquals("Bearer test-secret-key", authHeader.get());
            assertTrue(bodyRecibido.get().contains("mistral-small-latest"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void fallaControladamenteCuandoNoEstaConfigurado() {
        MistralClient client = new MistralClient("https://api.mistral.ai", "", "mistral-small-latest");
        assertFalse(client.isConfigured());
        assertThrows(IllegalStateException.class, () -> client.generarRespuesta("sys", "hola"));
    }
}
