package com.library.demo.biblioteca.aplicacao;

import java.util.UUID;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;
import com.library.demo.biblioteca.persistencia.ImagemBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Toda leitura do binário revalida o acesso; os arquivos não são publicados em /uploads. */
@Service
@Transactional(readOnly = true)
public class ConsultaImagemBiblioteca {
    private final BibliotecaRepository bibliotecas;
    private final ImagemBibliotecaRepository imagens;
    private final AcessoBibliotecaPrivada acesso;
    private final ConsultaSolicitacoesBiblioteca pedidos;
    public ConsultaImagemBiblioteca(BibliotecaRepository bibliotecas, ImagemBibliotecaRepository imagens,
            AcessoBibliotecaPrivada acesso, ConsultaSolicitacoesBiblioteca pedidos) {
        this.bibliotecas = bibliotecas; this.imagens = imagens; this.acesso = acesso; this.pedidos = pedidos;
    }
    public byte[] daBiblioteca(Long id, Authentication autenticacao) {
        var biblioteca = bibliotecas.findById(id).filter(b -> Boolean.TRUE.equals(b.getAtiva())
                && acesso.permitido(b, autenticacao)).orElseThrow(this::ausente);
        return imagens.findByBibliotecaId(biblioteca.getId()).orElseThrow(this::ausente).getConteudo();
    }
    public byte[] doPedido(UUID id, Authentication autenticacao) {
        pedidos.exigirImagemPendente(autenticacao, id);
        return imagens.findBySolicitacaoId(id).orElseThrow(this::ausente).getConteudo();
    }
    private ExcecaoRecursoNaoEncontrado ausente() { return new ExcecaoRecursoNaoEncontrado("Imagem não encontrada."); }
}
