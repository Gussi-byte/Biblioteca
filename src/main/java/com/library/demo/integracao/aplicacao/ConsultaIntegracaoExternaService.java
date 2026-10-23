package com.library.demo.integracao.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;
import com.library.demo.integracao.dominio.IntegracaoExterna;
import com.library.demo.integracao.persistencia.IntegracaoExternaRepository;

/** Confirma se um provedor cadastrado pode receber novas chamadas. */
@Service
public class ConsultaIntegracaoExternaService {

    private final IntegracaoExternaRepository integracoes;

    public ConsultaIntegracaoExternaService(IntegracaoExternaRepository integracoes) {
        this.integracoes = integracoes;
    }

    @Transactional(readOnly = true)
    public IntegracaoExterna exigirAtiva(CodigoIntegracaoExterna codigo) {
        IntegracaoExterna integracao = integracoes.findByCodigo(codigo)
                .orElseThrow(() -> new ExcecaoServicoExternoIndisponivel(
                        "A integração externa solicitada não está configurada."));

        if (!integracao.estaAtiva()) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A integração " + integracao.getNome() + " está desativada.");
        }
        return integracao;
    }
}
