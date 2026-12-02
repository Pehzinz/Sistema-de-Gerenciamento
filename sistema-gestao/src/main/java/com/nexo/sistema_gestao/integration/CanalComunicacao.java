package com.nexo.sistema_gestao.integration;

/** Ponto de extensão para Telegram, WhatsApp ou outro canal de mensagens. */
public interface CanalComunicacao extends IntegracaoExterna {
    /** O adaptador deve validar o destinatário e informar falhas de entrega. */
    void enviarMensagem(String destinatario, String texto);
}
