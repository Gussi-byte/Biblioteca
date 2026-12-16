package com.library.demo.biblioteca.aplicacao;

public interface EnvioAvisoBiblioteca {
    boolean disponivel();
    void enviar(String destinatario, String assunto, String texto, String html);
    String enderecoSuporte();
}
