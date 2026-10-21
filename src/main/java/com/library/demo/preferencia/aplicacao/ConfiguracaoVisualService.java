package com.library.demo.preferencia.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.preferencia.aplicacao.dto.ConfiguracaoVisualResponse;
import com.library.demo.preferencia.dominio.ConfiguracaoVisual;
import com.library.demo.preferencia.dominio.TemaBiblioteca;
import com.library.demo.preferencia.persistencia.ConfiguracaoVisualRepository;
import com.library.demo.usuario.dominio.Usuario;

/**
 * Consulta e atualiza o tema institucional, validando o código informado e registrando
 * o administrador responsável pela mudança.
 */
@Service
public class ConfiguracaoVisualService {

    private final ConfiguracaoVisualRepository configuracoes;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public ConfiguracaoVisualService(
            ConfiguracaoVisualRepository configuracoes,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.configuracoes = configuracoes;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    @Transactional(readOnly = true)
    public ConfiguracaoVisualResponse obter() {
        Biblioteca biblioteca = bibliotecaAtual.obter();
        return configuracoes.findByBiblioteca_Id(biblioteca.getId())
                .map(ConfiguracaoVisualResponse::de)
                .orElseGet(ConfiguracaoVisualResponse::padrao);
    }

    @Transactional
    public ConfiguracaoVisualResponse atualizarTema(
            String codigoTema,
            Usuario responsavel) {
        TemaBiblioteca tema = TemaBiblioteca.porCodigo(codigoTema);
        Biblioteca biblioteca = bibliotecaAtual.obter();
        ConfiguracaoVisual configuracao = configuracoes
                .findByBiblioteca_Id(biblioteca.getId())
                .orElseGet(() -> ConfiguracaoVisual.padrao(biblioteca));

        configuracao.alterarTema(
                tema,
                responsavel == null ? null : responsavel.getEmail());

        return ConfiguracaoVisualResponse.de(configuracoes.save(configuracao));
    }
}
