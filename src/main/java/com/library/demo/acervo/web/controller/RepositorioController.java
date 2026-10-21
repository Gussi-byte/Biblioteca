package com.library.demo.acervo.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.catalogo.persistencia.CategoriaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Controller responsável pela interface web do repositório. Gerencia a exibição
 * da lista de obras e o processamento dos formulários de cadastro.
 */
@Controller
@RequestMapping("/repositorio")
public class RepositorioController {

    private final ObraService obraService;
    private final CategoriaRepository categoriaRepository;

    public RepositorioController(
            ObraService obraService,
            CategoriaRepository categoriaRepository
    ) {
        this.obraService = obraService;
        this.categoriaRepository = categoriaRepository;
    }

    /**
     * Carrega a página principal do repositório, preparando os dados
     * necessários para o formulário de cadastro e a listagem de obras
     * existentes.
     */
    @GetMapping
    public String repositorio(Model model) {
        model.addAttribute("obra", new Obra());
        model.addAttribute("obras", obraService.listarTodas());
        model.addAttribute("statusObra", StatusObra.values());
        model.addAttribute("categorias", categoriaRepository.findAll());

        return "repositorio";
    }

    /**
     * Processa a submissão do formulário de criação de obra. Recebe os dados da
     * obra, strings de apoio para relacionamentos e o arquivo de capa.
     */
    @PostMapping("/salvar")
    public String salvarObra(
            @ModelAttribute Obra obra,
            @ModelAttribute ItemAcervoCriacaoRequest itemAcervo,
            @RequestParam(required = false) String autorNomes,
            @RequestParam(required = false) String categoriasNomes,
            @RequestParam(
                    value = "arquivoCapa",
                    required = false
            ) MultipartFile arquivoCapa,
            RedirectAttributes redirecionamento
    ) {
        try {
            obraService.salvarComRelacionamentos(
                    obra,
                    autorNomes,
                    categoriasNomes,
                    arquivoCapa,
                    itemAcervo);
            redirecionamento.addFlashAttribute(
                    "mensagemSucesso",
                    "O item foi adicionado ao acervo.");
        } catch (IllegalArgumentException
                | ExcecaoConflitoNegocio
                | ExcecaoRecursoNaoEncontrado erro) {
            redirecionamento.addFlashAttribute("mensagemErro", erro.getMessage());
        }

        return "redirect:/repositorio";
    }
}
