package com.nexo.sistema_gestao.service;

import com.nexo.sistema_gestao.integration.ProvedorIa;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/** Regras do agente independentes da API de IA escolhida para a instalação. */
@Service
public class AgenteIaService {
    private final ProvedorIa provedor;
    private final Clock clock;
    private final int limiteDiario;
    private LocalDate dia;
    private int consultas;

    public AgenteIaService(ProvedorIa provedor, Clock clock,
                          @Value("${integrations.ai.daily-limit:20}") int limiteDiario) {
        if (limiteDiario < 1) throw new IllegalArgumentException("AI_DAILY_LIMIT deve ser positivo.");
        this.provedor = provedor;
        this.clock = clock.withZone(ZoneId.of("America/Sao_Paulo"));
        this.limiteDiario = limiteDiario;
    }

    private synchronized boolean reservarConsulta() {
        LocalDate hoje = LocalDate.now(clock);
        if (!hoje.equals(dia)) { dia = hoje; consultas = 0; }
        if (consultas >= limiteDiario) return false;
        consultas++;
        return true;
    }

    public String perguntarParaIA(String contexto) {
        if (!provedor.configurada()) return "O agente de IA ainda não foi configurado. As consultas rápidas continuam disponíveis.";
        if (!reservarConsulta()) return "Limite diário de consultas atingido. Retorne amanhã.";
        try {
            String resposta = provedor.responder(contexto);
            return resposta == null || resposta.isBlank()
                    ? "O agente não retornou uma resposta. Tente novamente." : resposta;
        } catch (RuntimeException exception) {
            // Não registrar prompts, chaves, respostas privadas nem URLs autenticadas.
            org.slf4j.LoggerFactory.getLogger(AgenteIaService.class).warn("Falha ao consultar o provedor de IA");
            return "Não foi possível consultar o agente agora. Tente novamente mais tarde.";
        }
    }
}
