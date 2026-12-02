package com.nexo.sistema_gestao.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiServiceTests {
    @Test void adapterUsesTheConfiguredModelAndKeepsTheKeyOutOfTheUrl() {
        var gemini = new GeminiService("chave-ficticia", "modelo-teste");
        var server = MockRestServiceServer.bindTo((RestTemplate) ReflectionTestUtils.getField(gemini, "client")).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/modelo-teste:generateContent"))
                .andExpect(method(HttpMethod.POST)).andExpect(header("x-goog-api-key", "chave-ficticia"))
                .andExpect(content().json("{\"contents\":[{\"parts\":[{\"text\":\"estoque da empresa autenticada\"}]}]}"))
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Resposta do provedor\"}]}}]}", MediaType.APPLICATION_JSON));
        assertEquals("Resposta do provedor", gemini.responder("estoque da empresa autenticada"));
        server.verify();
    }
}
