package com.nexo.sistema_gestao.integration;

/** Recebe o contexto já limitado à empresa autenticada. Não deve executar ações no negócio. */
public interface ProvedorIa extends IntegracaoExterna {
    String responder(String contexto);
}
