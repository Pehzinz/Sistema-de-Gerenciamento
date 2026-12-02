package com.nexo.sistema_gestao.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexo.sistema_gestao.integration.ProvedorIa;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.util.List;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "integrations.ai.provider", havingValue = "gemini")
public class GeminiService implements ProvedorIa {
    private final String apiKey;
    private final String model;
    private final RestTemplate client;
    private final ObjectMapper mapper = new ObjectMapper();

    public GeminiService(@Value("${AI_API_KEY:}") String apiKey,
                         @Value("${AI_MODEL:}") String model) {
        if (apiKey.isBlank()) throw new IllegalArgumentException("Configure AI_API_KEY ao selecionar AI_PROVIDER=gemini.");
        this.apiKey = apiKey.trim();
        if (!model.matches("[a-zA-Z0-9.-]+")) throw new IllegalArgumentException("Configure AI_MODEL com um modelo disponível na sua conta.");
        this.model = model;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(20000);
        client = new RestTemplate(factory);
    }

    @Override public String provedor() { return "gemini"; }
    @Override public boolean configurada() { return true; }

    @Override public String responder(String prompt) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);
        var body = Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
        try {
            var response = client.postForEntity("https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent", new HttpEntity<>(body, headers), String.class);
            JsonNode text = mapper.readTree(response.getBody()).path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text");
            return text.isTextual() ? text.asText() : "O agente não retornou uma resposta. Tente novamente.";
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Resposta inválida do provedor de IA.");
        }
    }
}
