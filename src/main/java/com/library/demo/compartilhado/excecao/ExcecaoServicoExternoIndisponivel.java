package com.library.demo.compartilhado.excecao;

/** Falha controlada ao consultar um servico mantido fora da aplicacao. */
public class ExcecaoServicoExternoIndisponivel extends RuntimeException {

    public ExcecaoServicoExternoIndisponivel(String mensagem) {
        super(mensagem);
    }

    public ExcecaoServicoExternoIndisponivel(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
