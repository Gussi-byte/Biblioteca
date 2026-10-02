package com.library.demo.preferencia.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.preferencia.dto.ConfiguracaoVisualRespostaDTO;
import com.library.demo.preferencia.model.ConfiguracaoVisual;
import com.library.demo.preferencia.model.TemaBiblioteca;
import com.library.demo.preferencia.repository.ConfiguracaoVisualRepository;
import com.library.demo.usuario.model.Usuario;

/**
 * Consulta e atualiza o tema global, validando o código informado e registrando
 * o administrador responsável pela mudança.
 */
@Service
public class ConfiguracaoVisualService {

    private final ConfiguracaoVisualRepository configuracoes;

    public ConfiguracaoVisualService(ConfiguracaoVisualRepository configuracoes) {
        this.configuracoes = configuracoes;
    }

    @Transactional(readOnly = true)
    public ConfiguracaoVisualRespostaDTO obter() {
        return configuracoes.findById(ConfiguracaoVisual.ID_GLOBAL)
                .map(ConfiguracaoVisualRespostaDTO::de)
                .orElseGet(ConfiguracaoVisualRespostaDTO::padrao);
    }

    @Transactional
    public ConfiguracaoVisualRespostaDTO atualizarTema(
            String codigoTema,
            Usuario responsavel) {
        TemaBiblioteca tema = TemaBiblioteca.porCodigo(codigoTema);
        ConfiguracaoVisual configuracao = configuracoes
                .findById(ConfiguracaoVisual.ID_GLOBAL)
                .orElseGet(ConfiguracaoVisual::padrao);

        configuracao.alterarTema(
                tema,
                responsavel == null ? null : responsavel.getEmail());

        return ConfiguracaoVisualRespostaDTO.de(configuracoes.save(configuracao));
    }
}
