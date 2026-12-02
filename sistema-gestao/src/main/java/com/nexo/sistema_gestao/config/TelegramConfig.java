package com.nexo.sistema_gestao.config;

import com.nexo.sistema_gestao.service.TelegramService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.BotSession;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Configuration
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "integrations.communication.provider", havingValue = "telegram")
public class TelegramConfig {

    @Bean(destroyMethod = "stop")
    public BotSession telegramBotSession(TelegramService telegramService) {
        try {
            // Cria a sessão de escuta oficial do Telegram
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            // Registra o nosso bot (TelegramService) para começar a ouvir as mensagens
            return api.registerBot(telegramService);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Não foi possível iniciar o Telegram. Verifique as credenciais e a conexão do backend.");
        }
    }
}
