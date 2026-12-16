package com.library.demo.biblioteca.aplicacao;

import com.library.demo.biblioteca.dominio.SolicitacaoCriacaoBiblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import org.springframework.web.util.HtmlUtils;

/** HTML sem recursos externos. Todo conteúdo fornecido por contas é escapado como texto. */
final class ConteudoAvisoBiblioteca {
    private ConteudoAvisoBiblioteca() { }

    static Conteudo resultado(SolicitacaoCriacaoBiblioteca pedido) {
        String titulo;
        String descricao;
        String detalhes = "";
        switch (pedido.getEstado()) {
            case APROVADA -> {
                titulo = "Biblioteca aprovada";
                descricao = pedido.getDados().getVisibilidade() == VisibilidadeBiblioteca.PUBLICA
                        ? "Sua biblioteca foi aprovada e está publicada na galeria do Pórtico."
                        : "Sua biblioteca foi aprovada e está publicada com acesso privado, disponível somente para contas autorizadas.";
                descricao += " Você já pode acessá-la com sua conta e iniciar a gestão do acervo.";
            }
            case RECUSADA -> {
                titulo = "Pedido de biblioteca recusado";
                descricao = "Seu pedido não foi aprovado. Confira o motivo informado pela administração do portal.";
                String categoria = pedido.getCategoriaRecusa() == null ? "Não informada" : pedido.getCategoriaRecusa().getRotulo();
                detalhes = "Categoria: " + categoria + "\nJustificativa: " + pedido.getMotivo();
            }
            case EXPIRADA -> {
                titulo = "Pedido de biblioteca expirado";
                descricao = "O prazo de avaliação do seu pedido foi encerrado. Você pode enviar um novo formulário pelo Pórtico.";
            }
            default -> throw new IllegalArgumentException("O pedido ainda não tem resultado para comunicar.");
        }
        String identificacao = "Biblioteca: " + pedido.getDados().getNome() + "\nProtocolo: " + pedido.getId();
        String texto = "Pórtico — " + titulo + "\n\n" + descricao + "\n\n" + identificacao
                + (detalhes.isEmpty() ? "" : "\n\n" + detalhes);
        String html = moldura(titulo, "<p style=\"margin:0 0 24px;line-height:1.7\">" + escapar(descricao) + "</p>"
                + quadro(identificacao) + (detalhes.isEmpty() ? "" : quadro(detalhes)));
        return new Conteudo(titulo, texto, html);
    }

    static String textoFormatado(String titulo, String texto) {
        return moldura(titulo, quadro(texto));
    }
    private static String quadro(String texto) {
        return "<div style=\"margin:16px 0;padding:20px;border:1px solid #ddd7e8;border-radius:12px;background:#f6f4fa;line-height:1.7;overflow-wrap:anywhere\">"
                + escapar(texto).replace("\r\n", "\n").replace("\r", "\n").replace("\n", "<br>") + "</div>";
    }
    private static String moldura(String titulo, String corpo) {
        return "<!doctype html><html lang=\"pt-BR\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"></head>"
                + "<body style=\"margin:0;padding:24px 12px;background:#f1eff5;color:#262330;font-family:Arial,sans-serif\">"
                + "<table role=\"presentation\" style=\"width:100%;max-width:600px;margin:auto;border:1px solid #ddd7e8;border-radius:16px;background:#ffffff\"><tr><td style=\"padding:32px 24px\">"
                + "<p style=\"margin:0 0 12px;color:#62507d;font-weight:bold;letter-spacing:2px\">PÓRTICO</p>"
                + "<h1 style=\"margin:0 0 20px;font-size:24px;line-height:1.3\">" + escapar(titulo) + "</h1>" + corpo
                + "<p style=\"margin:24px 0 0;color:#635d70;font-size:12px;line-height:1.6\">Mensagem automática sobre seu pedido de criação de biblioteca.</p>"
                + "</td></tr></table></body></html>";
    }
    private static String escapar(String texto) { return HtmlUtils.htmlEscape(texto, "UTF-8"); }
    record Conteudo(String assunto, String texto, String html) { }
}
