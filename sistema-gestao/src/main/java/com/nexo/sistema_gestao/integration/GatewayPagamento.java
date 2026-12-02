package com.nexo.sistema_gestao.integration;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Contrato para um futuro checkout. O PDV atual registra pagamentos manuais e não chama este gateway.
 * O adaptador deve usar credenciais do servidor e a chave de idempotência ao criar uma cobrança.
 */
public interface GatewayPagamento extends IntegracaoExterna {
    Cobranca criarCobranca(Pedido pedido);
    Cobranca consultarCobranca(Long empresaId, String idExterno);

    /** Validar assinatura sobre o corpo original ANTES de interpretar ou confiar no evento. */
    Evento verificarWebhook(byte[] corpoOriginal, Map<String, String> cabecalhos);

    record Pedido(Long empresaId, String referenciaPedido, BigDecimal valor, String moeda,
                  String chaveIdempotencia) {
        public Pedido {
            if (empresaId == null || empresaId <= 0 || referenciaPedido == null || referenciaPedido.isBlank()
                    || valor == null || valor.signum() <= 0 || valor.scale() > 2
                    || moeda == null || !moeda.matches("[A-Z]{3}")
                    || chaveIdempotencia == null || chaveIdempotencia.isBlank()) {
                throw new IllegalArgumentException("Informe empresa, referência, valor monetário, moeda e chave de idempotência válidos.");
            }
        }
    }

    enum Status { PENDENTE, APROVADO, RECUSADO, CANCELADO, ESTORNADO }

    record Cobranca(String idExterno, Status status, String urlCheckout, String codigoPix) {}
    record Evento(String idEvento, String idExterno, String referenciaPedido, Status status) {}
}
