package com.nexo.sistema_gestao;

import com.nexo.sistema_gestao.config.IntegracoesConfig;
import com.nexo.sistema_gestao.integration.*;
import com.nexo.sistema_gestao.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class IntegracoesConfigTests {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(IntegracoesConfig.class, GeminiService.class, TelegramService.class, AgenteIaService.class)
            .withBean(Clock.class, Clock::systemUTC);

    @Test void defaultsDoNotEnableOldAccountsOrPretendToChargeOrSend() {
        context.withPropertyValues("GEMINI_API_KEY=legacy-test-value", "BOT_TOKEN=legacy-test-value",
                "TELEGRAM_ENABLED=true", "telegrambots.enabled=true").run(app -> {
            assertThat(app).hasNotFailed().hasSingleBean(ProvedorIa.class)
                    .hasSingleBean(GatewayPagamento.class).hasSingleBean(CanalComunicacao.class)
                    .doesNotHaveBean(TelegramService.class).doesNotHaveBean(GeminiService.class);
            assertFalse(app.getBean(ProvedorIa.class).configurada());
            assertFalse(app.getBean(GatewayPagamento.class).configurada());
            assertFalse(app.getBean(CanalComunicacao.class).configurada());
            var pagamento = app.getBean(GatewayPagamento.class);
            assertEquals(503, assertThrows(ResponseStatusException.class,
                    () -> pagamento.criarCobranca(null)).getStatusCode().value());
            assertThrows(ResponseStatusException.class, () -> pagamento.verificarWebhook(new byte[0], Map.of()));
            assertThrows(ResponseStatusException.class,
                    () -> app.getBean(CanalComunicacao.class).enviarMensagem("destinatario", "mensagem"));
        });
    }

    @Test void selectingGeminiRequiresNewCredentialsAndModel() {
        context.withPropertyValues("integrations.ai.provider=gemini").run(app -> assertThat(app).hasFailed());
        context.withPropertyValues("integrations.ai.provider=gemini", "AI_API_KEY=test-key", "AI_MODEL=modelo-teste")
                .run(app -> {
                    assertThat(app).hasNotFailed().hasSingleBean(ProvedorIa.class);
                    assertEquals("gemini", app.getBean(ProvedorIa.class).provedor());
                    assertTrue(app.getBean(ProvedorIa.class).configurada());
                });
    }

    @Test void selectingAnAdapterThatWasNotImplementedFailsInsteadOfFallingBack() {
        context.withPropertyValues("integrations.ai.provider=provedor-inexistente")
                .run(app -> assertThat(app).hasFailed());
    }

    @Test void telegramIdentityBelongsToTheInstaller() {
        assertEquals("MinhaLoja_bot", new TelegramService("token-ficticio", "MinhaLoja_bot").getBotUsername());
        assertThrows(IllegalArgumentException.class, () -> new TelegramService("", "MinhaLoja_bot"));
        assertThrows(IllegalArgumentException.class, () -> new TelegramService("token-ficticio", ""));
        assertThrows(IllegalArgumentException.class, () -> new GeminiService("test-key", "../modelo"));
    }
}
