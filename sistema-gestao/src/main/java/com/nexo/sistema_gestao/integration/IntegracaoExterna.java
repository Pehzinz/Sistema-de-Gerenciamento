package com.nexo.sistema_gestao.integration;

/** Metadados de configuração; não representam um teste de conexão com o provedor. */
public interface IntegracaoExterna {
    String provedor();
    boolean configurada();
}
