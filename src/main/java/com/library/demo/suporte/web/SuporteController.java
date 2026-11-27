package com.library.demo.suporte.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import com.library.demo.suporte.aplicacao.ServicoSuporte;

/** Página pública do portal; não troca a instituição ou o perfil da conta. */
@Controller
public class SuporteController {
    private final ServicoSuporte suporte;
    public SuporteController(ServicoSuporte suporte) { this.suporte = suporte; }

    @GetMapping("/portal/suporte")
    public String exibir(Model modelo, CsrfToken csrf) {
        csrf.getToken();
        modelo.addAttribute("suporteDisponivel", suporte.disponivel());
        return "portal/suporte/pagina";
    }
}
