package com.nexo.sistema_gestao.service;

import com.nexo.sistema_gestao.integration.ProvedorIa;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgenteIaServiceTests {
    private final ProvedorIa provedor = mock(ProvedorIa.class);
    private final Clock clock = mock(Clock.class);

    private AgenteIaService agente(int limite) {
        when(clock.withZone(any())).thenReturn(clock);
        when(clock.getZone()).thenReturn(ZoneId.of("America/Sao_Paulo"));
        when(clock.instant()).thenReturn(Instant.parse("2026-12-02T15:00:00Z"));
        return new AgenteIaService(provedor, clock, limite);
    }

    @Test void optionalAiDoesNotCallAnyProvider() {
        assertTrue(agente(20).perguntarParaIA("estoque").contains("consultas rápidas"));
        verify(provedor, never()).responder(anyString());
    }

    @Test void quotaIsIndependentOfProviderAndResetsOnTheNextBusinessDay() {
        var agente = agente(1);
        when(provedor.configurada()).thenReturn(true);
        when(provedor.responder("contexto")).thenReturn("resposta");
        assertEquals("resposta", agente.perguntarParaIA("contexto"));
        when(clock.instant()).thenReturn(Instant.parse("2026-12-03T02:59:59Z"));
        assertTrue(agente.perguntarParaIA("contexto").contains("Limite diário"));
        when(clock.instant()).thenReturn(Instant.parse("2026-12-03T03:00:00Z"));
        assertEquals("resposta", agente.perguntarParaIA("contexto"));
        verify(provedor, times(2)).responder("contexto");
    }

    @Test void providerErrorsDoNotExposeKeysOrExceptionBodies() {
        var agente = agente(2);
        when(provedor.configurada()).thenReturn(true);
        when(provedor.responder(anyString())).thenThrow(new IllegalStateException("segredo-do-provedor"));
        String resposta = agente.perguntarParaIA("contexto");
        assertTrue(resposta.contains("Não foi possível"));
        assertFalse(resposta.contains("segredo-do-provedor"));
    }
}
