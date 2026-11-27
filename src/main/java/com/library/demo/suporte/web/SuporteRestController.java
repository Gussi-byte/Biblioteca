package com.library.demo.suporte.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletRequestWrapper;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.library.demo.suporte.aplicacao.ServicoSuporte;
import com.library.demo.suporte.aplicacao.dto.SuporteRequest;

/** API pública com CSRF; o endereço de resposta não serve como identidade autenticada. */
@RestController
@RequestMapping("/api/portal/suporte")
public class SuporteRestController {
    private final ServicoSuporte suporte;
    public SuporteRestController(ServicoSuporte suporte) { this.suporte = suporte; }

    @PostMapping
    public ResponseEntity<EnvioResponse> enviar(@Valid @RequestBody SuporteRequest dados, HttpServletRequest requisicao) {
        String protocolo = suporte.enviar(dados, origemConexao(requisicao));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
                new EnvioResponse(protocolo, "Sua mensagem foi encaminhada à equipe do portal."));
    }

    private String origemConexao(HttpServletRequest requisicao) {
        // ForwardedHeaderFilter pode substituir remoteAddr usando cabeçalhos.
        // O limite deste canal usa somente o peer original da conexão servlet.
        ServletRequest origem = requisicao;
        while (origem instanceof ServletRequestWrapper wrapper) origem = wrapper.getRequest();
        return origem.getRemoteAddr();
    }

    public record EnvioResponse(String protocolo, String mensagem) { }
}
