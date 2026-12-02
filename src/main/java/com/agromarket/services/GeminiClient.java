package com.agromarket.services;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP para consultar la API generateContent de Google Gemini.
 */
@Component
public class GeminiClient {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    @Autowired
    public GeminiClient(
            @Value("${agromarket.ai.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
            @Value("${agromarket.ai.gemini.api-key:}") String apiKey,
            @Value("${agromarket.ai.gemini.model:gemini-3.5-flash-lite}") String model) {
        this(RestClient.builder().baseUrl(baseUrl).build(), apiKey, model);
    }

    GeminiClient(RestClient restClient, String apiKey, String model) {
        this.restClient = restClient;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = (model != null && !model.trim().isEmpty()) ? model.trim() : "gemini-3.5-flash-lite";
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    /**
     * Envía instrucciones de sistema (con contexto RAG) y el mensaje del usuario a Gemini.
     */
    public String generarRespuesta(String systemPrompt, String userMessage) {
        if (!isConfigured()) {
            throw new IllegalStateException("Gemini API no está configurada.");
        }

        GeminiRequest body = new GeminiRequest(
                new GeminiContent(null, List.of(new GeminiPart(systemPrompt))),
                List.of(new GeminiContent("user", List.of(new GeminiPart(userMessage)))),
                new GenerationConfig(0.3, 400));

        GeminiResponse response = restClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1beta/models/{model}:generateContent")
                        .queryParam("key", apiKey)
                        .build(model))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(GeminiResponse.class);

        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new IllegalStateException("Respuesta vacía de Gemini API.");
        }

        GeminiContent content = response.candidates().get(0).content();
        if (content == null || content.parts() == null || content.parts().isEmpty()) {
            throw new IllegalStateException("Contenido vacío en la respuesta de Gemini API.");
        }

        String text = content.parts().get(0).text();
        if (text == null || text.isBlank()) {
            throw new IllegalStateException("Texto vacío en la respuesta de Gemini API.");
        }
        return text.trim();
    }

    public record GeminiRequest(
            GeminiContent system_instruction,
            List<GeminiContent> contents,
            GenerationConfig generationConfig) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeminiContent(String role, List<GeminiPart> parts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeminiPart(String text) {
    }

    public record GenerationConfig(double temperature, int maxOutputTokens) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeminiCandidate(GeminiContent content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeminiResponse(List<GeminiCandidate> candidates) {
    }
}
