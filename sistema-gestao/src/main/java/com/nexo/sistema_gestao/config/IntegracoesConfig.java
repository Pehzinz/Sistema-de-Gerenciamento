package com.nexo.sistema_gestao.config;

import com.nexo.sistema_gestao.integration.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

/** Cada integração recebe exatamente um bean, selecionado pelo provedor no ambiente. */
@Configuration(proxyBeanMethods = false)
public class IntegracoesConfig {
    @Bean
    @ConditionalOnProperty(name = "integrations.ai.provider", havingValue = "none", matchIfMissing = true)
    ProvedorIa iaDesativada() {
        return new ProvedorIa() {
            public String provedor() { return "none"; }
            public boolean configurada() { return false; }
            public String responder(String contexto) { throw indisponivel("O agente de IA não está configurado."); }
        };
    }

    @Bean
    @ConditionalOnProperty(name = "integrations.payment.provider", havingValue = "none", matchIfMissing = true)
    GatewayPagamento pagamentoDesativado() {
        return new GatewayPagamento() {
            public String provedor() { return "none"; }
            public boolean configurada() { return false; }
            public Cobranca criarCobranca(Pedido pedido) { throw indisponivel("A cobrança online não está configurada."); }
            public Cobranca consultarCobranca(Long empresaId, String idExterno) { throw indisponivel("A cobrança online não está configurada."); }
            public Evento verificarWebhook(byte[] corpoOriginal, Map<String, String> cabecalhos) {
                throw indisponivel("O recebimento de pagamentos não está configurado.");
            }
        };
    }

    @Bean
    @ConditionalOnProperty(name = "integrations.communication.provider", havingValue = "none", matchIfMissing = true)
    CanalComunicacao comunicacaoDesativada() {
        return new CanalComunicacao() {
            public String provedor() { return "none"; }
            public boolean configurada() { return false; }
            public void enviarMensagem(String destinatario, String texto) {
                throw indisponivel("O canal de comunicação não está configurado.");
            }
        };
    }

    private static ResponseStatusException indisponivel(String mensagem) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, mensagem);
    }
}
