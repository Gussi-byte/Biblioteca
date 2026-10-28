package com.library.demo.catalogo.aplicacao;

import org.springframework.stereotype.Service;

import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;
import com.library.demo.integracao.aplicacao.ConsultaIntegracaoExternaService;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;

/** Valida e coordena consultas de catalogacao feitas a uma fonte externa. */
@Service
public class ConsultaCatalogoExternoService {

    private static final int TAMANHO_PADRAO = 8;
    private static final int TAMANHO_MAXIMO = 20;
    private static final int PAGINA_MAXIMA = 1000;
    private static final int TAMANHO_TERMO_MAXIMO = 120;
    private static final int TAMANHO_ID_MAXIMO = 32;

    private final CatalogoExternoGateway catalogoExterno;
    private final ConsultaIntegracaoExternaService integracoesExternas;

    public ConsultaCatalogoExternoService(
            CatalogoExternoGateway catalogoExterno,
            ConsultaIntegracaoExternaService integracoesExternas) {
        this.catalogoExterno = catalogoExterno;
        this.integracoesExternas = integracoesExternas;
    }

    public PaginaResponse<ObraExternaResumoResponse> pesquisar(
            String termo,
            Integer pagina,
            Integer tamanho) {
        String termoValidado = validarTermo(termo);
        int paginaValidada = validarPagina(pagina);
        int tamanhoValidado = validarTamanho(tamanho);
        exigirOpenLibraryAtiva();
        return catalogoExterno.pesquisarObras(
                termoValidado,
                paginaValidada,
                tamanhoValidado);
    }

    public PaginaResponse<EdicaoExternaResumoResponse> listarEdicoes(
            String obraExternaId,
            Integer pagina,
            Integer tamanho) {
        String idValidado = validarIdObra(obraExternaId);
        int paginaValidada = validarPagina(pagina);
        int tamanhoValidado = validarTamanho(tamanho);
        exigirOpenLibraryAtiva();
        return catalogoExterno.listarEdicoes(
                idValidado,
                paginaValidada,
                tamanhoValidado);
    }

    public ObraExternaDetalheResponse detalhar(String obraExternaId) {
        String idValidado = validarIdObra(obraExternaId);
        exigirOpenLibraryAtiva();
        return catalogoExterno.detalharObra(idValidado);
    }

    public EdicaoExternaResumoResponse detalharEdicao(
            String obraExternaId,
            String edicaoExternaId) {
        String obraValidada = validarIdObra(obraExternaId);
        String edicaoValidada = validarIdEdicao(edicaoExternaId);
        exigirOpenLibraryAtiva();
        return catalogoExterno.detalharEdicao(obraValidada, edicaoValidada);
    }

    public CapaExternaResponse baixarCapa(String identificadorCapa) {
        if (identificadorCapa == null
                || !identificadorCapa.matches("[1-9][0-9]{0,18}")) {
            throw new IllegalArgumentException(
                    "O identificador da capa externa é inválido.");
        }
        exigirOpenLibraryAtiva();
        return catalogoExterno.baixarCapa(identificadorCapa);
    }

    private void exigirOpenLibraryAtiva() {
        integracoesExternas.exigirAtiva(CodigoIntegracaoExterna.OPEN_LIBRARY);
    }

    private String validarTermo(String termo) {
        if (termo == null || termo.isBlank()) {
            throw new IllegalArgumentException("Informe um termo para pesquisar na Open Library.");
        }

        String valor = termo.trim();
        if (valor.length() > TAMANHO_TERMO_MAXIMO) {
            throw new IllegalArgumentException(
                    "A pesquisa deve possuir no máximo "
                            + TAMANHO_TERMO_MAXIMO + " caracteres.");
        }
        if (valor.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(
                    "A pesquisa possui caracteres de controle nao permitidos.");
        }
        return valor;
    }

    private String validarIdObra(String obraExternaId) {
        if (obraExternaId == null || obraExternaId.isBlank()) {
            throw new IllegalArgumentException("A obra externa e obrigatoria.");
        }

        String valor = obraExternaId.trim();
        if (valor.length() > TAMANHO_ID_MAXIMO || !valor.matches("OL[0-9]+W")) {
            throw new IllegalArgumentException("Identificador de obra externa invalido.");
        }
        return valor;
    }

    private String validarIdEdicao(String edicaoExternaId) {
        if (edicaoExternaId == null || edicaoExternaId.isBlank()) {
            throw new IllegalArgumentException("A edição externa é obrigatória.");
        }

        String valor = edicaoExternaId.trim();
        if (valor.length() > TAMANHO_ID_MAXIMO || !valor.matches("OL[0-9]+M")) {
            throw new IllegalArgumentException(
                    "Identificador de edição externa inválido.");
        }
        return valor;
    }

    private int validarPagina(Integer pagina) {
        int valor = pagina == null ? 0 : pagina;
        if (valor < 0 || valor > PAGINA_MAXIMA) {
            throw new IllegalArgumentException(
                    "A pagina deve ficar entre 0 e " + PAGINA_MAXIMA + ".");
        }
        return valor;
    }

    private int validarTamanho(Integer tamanho) {
        int valor = tamanho == null ? TAMANHO_PADRAO : tamanho;
        if (valor <= 0 || valor > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "O tamanho da pagina deve ficar entre 1 e "
                            + TAMANHO_MAXIMO + ".");
        }
        return valor;
    }
}
