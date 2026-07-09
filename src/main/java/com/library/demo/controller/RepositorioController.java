package com.library.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.model.Obra;
import com.library.demo.model.StatusObra;
import com.library.demo.repository.CategoriaRepository;
import com.library.demo.service.ObraService;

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

    @GetMapping
    public String repositorio(Model model) {
        model.addAttribute("obra", new Obra());
        model.addAttribute("obras", obraService.listarTodas());
        model.addAttribute("statusObra", StatusObra.values());
        model.addAttribute("categorias", categoriaRepository.findAll());

        return "repositorio";
    }

    @PostMapping("/salvar")
    public String salvarObra(
            @ModelAttribute Obra obra,
            @RequestParam(required = false) String autorNomes,
            @RequestParam(required = false) String categoriasNomes,
            @RequestParam("arquivoCapa") MultipartFile arquivoCapa 
    ) {

        obraService.salvarComRelacionamentos(obra, autorNomes, categoriasNomes, arquivoCapa);
        return "redirect:/repositorio";
    }
}