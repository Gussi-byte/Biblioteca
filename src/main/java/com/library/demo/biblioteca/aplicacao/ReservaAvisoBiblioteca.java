package com.library.demo.biblioteca.aplicacao;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import com.library.demo.biblioteca.dominio.EstadoSolicitacaoBiblioteca;
import com.library.demo.biblioteca.persistencia.SolicitacaoCriacaoBibliotecaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra uma única tentativa antes do SMTP. Resultado incerto não gera reenvio automático. */
@Service
public class ReservaAvisoBiblioteca {
    private final SolicitacaoCriacaoBibliotecaRepository pedidos;
    private final CotasCriacaoBiblioteca cotas;
    private final Clock relogio;
    public ReservaAvisoBiblioteca(SolicitacaoCriacaoBibliotecaRepository pedidos, CotasCriacaoBiblioteca cotas, Clock relogio) {
        this.pedidos = pedidos; this.cotas = cotas; this.relogio = relogio;
    }
    @Transactional
    public Aviso reservar(UUID id, String suporte) {
        cotas.bloquear();
        var pedido = pedidos.bloquear(id).orElse(null);
        if (pedido == null || pedido.getEstado() == EstadoSolicitacaoBiblioteca.CANCELADA) return null;
        boolean resultado = !pedido.avisoSuportePendente();
        if (resultado && (!pedido.avisoResultadoPendente() || pedido.getEstado() == EstadoSolicitacaoBiblioteca.PENDENTE))
            return null;
        var referencia = resultado ? pedido.getDecididoEm() : pedido.getCriadoEm();
        if (referencia == null || referencia.isBefore(relogio.instant().minus(Duration.ofDays(1)))) return null;
        pedido.marcarAviso(resultado, relogio.instant());
        var d = pedido.getDados();
        var conta = pedido.getSolicitante();
        if (resultado) {
            var conteudo = ConteudoAvisoBiblioteca.resultado(pedido);
            return new Aviso(id, conta.getEmail(), conteudo.assunto() + " | " + pedido.getId(), conteudo.texto(), conteudo.html());
        }
        String assunto = "Novo pedido de biblioteca";
        String texto = String.join("\n",
                "Pórtico — " + assunto,
                "Protocolo: " + pedido.getId(),
                "Estado: " + pedido.getEstado(),
                "Nome: " + d.getNome(),
                "Acesso: " + d.getVisibilidade(),
                "País: " + d.getPais(), "Cidade: " + d.getCidade(),
                "Região: " + opcional(d.getRegiao()), "Endereço: " + opcional(d.getEndereco()),
                "Apresentação: " + opcional(d.getDescricao()),
                "Horários: " + pedido.getHorarios().stream().map(h -> h.getDia() + ": " + h.getInicio() + "–" + h.getFim())
                        .collect(java.util.stream.Collectors.joining("; ")),
                "Acompanhe pelo Pórtico. Aprovação e recusa são realizadas no painel do portal.");
        return new Aviso(id, suporte, assunto + " | " + pedido.getId(), texto,
                ConteudoAvisoBiblioteca.textoFormatado(assunto, texto));
    }
    private String opcional(String texto) { return texto == null ? "Não informado" : texto; }
    public record Aviso(UUID pedido, String destinatario, String assunto, String texto, String html) { }
}
