package com.library.demo.acervo.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.aplicacao.ImportacaoCatalogoExternoService;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.aplicacao.dto.item.DadosObraRequest;
import com.library.demo.acervo.web.CamposFormularioObra;
import com.library.demo.acervo.aplicacao.ConsultaRepositorioService;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import com.library.demo.compartilhado.web.PaginaComIdentidadeVisual;

/**
 * Controller responsável pela interface web do repositório. Gerencia a exibição
 * da lista de obras e o processamento dos formulários de cadastro.
 */
@Controller
@RequestMapping("/repositorio")
public class RepositorioController implements PaginaComIdentidadeVisual {

    private final ObraService obraService;
    private final ConsultaRepositorioService consulta;
    private final ImportacaoCatalogoExternoService importacaoExterna;

    public RepositorioController(
            ObraService obraService,
            ConsultaRepositorioService consulta,
            ImportacaoCatalogoExternoService importacaoExterna
    ) {
        this.obraService = obraService;
        this.consulta = consulta;
        this.importacaoExterna = importacaoExterna;
    }

    @InitBinder
    void vincularSomentePeloConstrutor(WebDataBinder binder) {
        binder.setDeclarativeBinding(true);
    }

    /**
     * Carrega a página principal do repositório, preparando os dados
     * necessários para o formulário de cadastro e a listagem de obras
     * existentes.
     */
    @GetMapping
    public String repositorio(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "12") int tamanho,
            @RequestParam(defaultValue = "") String termo,
            @RequestParam(defaultValue = "titulo") String campo, Model model) {
        var resultado = consulta.consultar(pagina, tamanho, termo, campo);
        model.addAttribute("obra", DadosObraRequest.vazio());
        model.addAttribute("obras", resultado.getContent());
        model.addAttribute("paginaObras", resultado);
        model.addAttribute("termoBusca", termo);
        model.addAttribute("campoFiltro", campo);

        return "biblioteca/acervo/administracao/repositorio";
    }

    /**
     * Processa a submissão do formulário de criação de obra. Recebe os dados da
     * obra, strings de apoio para relacionamentos e o arquivo de capa.
     */
    @PostMapping("/salvar")
    public String salvarObra(
            @ModelAttribute DadosObraRequest dadosObra,
            @ModelAttribute ItemAcervoCriacaoRequest itemAcervo,
            @RequestParam(required = false) String autorNomes,
            @RequestParam(required = false) String categoriasNomes,
            @RequestParam(required = false) String obraExternaId,
            @RequestParam(required = false) String edicaoExternaId,
            @RequestParam(
                    value = "arquivoCapa",
                    required = false
            ) MultipartFile arquivoCapa,
            @RequestParam MultiValueMap<String, String> campos,
            RedirectAttributes redirecionamento
    ) {
        CamposFormularioObra.validar(campos, null);
        Obra obra = dadosObra.paraObra();
        try {
            boolean importacaoSolicitada = possuiTexto(obraExternaId)
                    || possuiTexto(edicaoExternaId);
            if (importacaoSolicitada) {
                importacaoExterna.importarOpenLibrary(
                        obraExternaId,
                        edicaoExternaId,
                        obra,
                        autorNomes,
                        categoriasNomes,
                        arquivoCapa,
                        itemAcervo);
            } else {
                obraService.salvarComRelacionamentos(
                        obra,
                        autorNomes,
                        categoriasNomes,
                        arquivoCapa,
                        itemAcervo);
            }
            redirecionamento.addFlashAttribute(
                    "mensagemSucesso",
                    importacaoSolicitada
                            ? mensagemImportacaoConcluida(obra)
                            : "O item foi adicionado ao acervo.");
        } catch (IllegalArgumentException
                | ExcecaoConflitoNegocio
                | ExcecaoRecursoNaoEncontrado
                | ExcecaoServicoExternoIndisponivel erro) {
            redirecionamento.addFlashAttribute("mensagemErro", erro.getMessage());
        }

        return "redirect:/repositorio";
    }

    private boolean possuiTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private String mensagemImportacaoConcluida(Obra obra) {
        if (obra.getCodigoCdu() == null || obra.getCodigoCdu().isBlank()) {
            return "A obra foi importada e adicionada ao acervo. "
                    + "O CDU pode ser preenchido posteriormente na edição.";
        }
        return "A obra foi importada e adicionada ao acervo.";
    }
}
