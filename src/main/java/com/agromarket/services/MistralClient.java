package com.agromarket.services;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP para consultar la API de Chat Completions de Mistral AI.
 */
@Component
public class MistralClient {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public MistralClient(String baseUrl, String apiKey, String model) {
        this(RestClient.builder().baseUrl(baseUrl).build(), apiKey, model);
    }

    @Autowired
    public MistralClient(
            @Value("${agromarket.ai.mistral.base-url:https://api.mistral.ai}") String baseUrl,
            @Value("${agromarket.ai.mistral.api-key:}") String apiKey,
            @Value("${agromarket.ai.mistral.model:mistral-small-latest}") String model,
            RestClient.Builder restClientBuilder) {
        this(restClientBuilder.baseUrl(baseUrl).build(), apiKey, model);
    }

    MistralClient(RestClient restClient, String apiKey, String model) {
        this.restClient = restClient;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = (model != null && !model.trim().isEmpty()) ? model.trim() : "mistral-small-latest";
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    /**
     * Envía un prompt de sistema (con contexto RAG) y el mensaje del usuario a Mistral.
     */
    public String generarRespuesta(String systemPrompt, String userMessage) {
        if (!isConfigured()) {
            throw new IllegalStateException("Mistral API no está configurada.");
        }

        MistralRequest body = new MistralRequest(
                model,
                0.3,
                350,
                List.of(
                        new MistralMessage("system", systemPrompt),
                        new MistralMessage("user", userMessage)));

        MistralResponse response = restClient.post()
                .uri("/v1/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(MistralResponse.class);

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("Respuesta vacía de Mistral AI.");
        }

        MistralMessage msg = response.choices().get(0).message();
        if (msg == null || msg.content() == null || msg.content().isBlank()) {
            throw new IllegalStateException("Contenido vacío en la respuesta de Mistral AI.");
        }
        return msg.content().trim();
    }

    public record MistralRequest(String model, double temperature, int max_tokens, List<MistralMessage> messages) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MistralMessage(String role, String content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MistralChoice(MistralMessage message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MistralResponse(List<MistralChoice> choices) {
    }
}
