package com.library.demo.suporte.aplicacao;

/** Informa quando o visitante pode tentar novamente, sem agendar envio automático. */
public class LimiteEnvioSuporte extends RuntimeException {
    private final long segundos;
    public LimiteEnvioSuporte(long segundos) {
        super("Aguarde alguns minutos antes de enviar outra mensagem.");
        this.segundos = segundos;
    }
    public long segundos() { return segundos; }
}
