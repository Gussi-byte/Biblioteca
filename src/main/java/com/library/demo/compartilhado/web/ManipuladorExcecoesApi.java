package com.library.demo.compartilhado.web;

import java.net.URI;
import java.util.UUID;

import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.ErrorResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Padroniza exceções de validação, conflito e recurso ausente em respostas JSON
 * com status HTTP coerente para todos os endpoints.
 */
@RestControllerAdvice
public class ManipuladorExcecoesApi {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> tratarCamposInvalidos(
            MethodArgumentNotValidException erro) {
        String mensagem = erro.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(campo -> campo.getDefaultMessage())
                .filter(texto -> texto != null && !texto.isBlank())
                .findFirst()
                .orElse("Verifique os campos informados.");

        return problema(HttpStatus.BAD_REQUEST, "CAMPOS_INVALIDOS", mensagem, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> tratarErroDeValidacao(
            IllegalArgumentException erro) {
        return problema(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA",
                mensagem(erro, "Requisição inválida."), null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> tratarParametroDeUrlInvalido() {
        return problema(HttpStatus.BAD_REQUEST, "PARAMETRO_INVALIDO", "Parâmetro de URL inválido.", null);
    }

    @ExceptionHandler(ExcecaoConflitoNegocio.class)
    public ResponseEntity<ProblemDetail> tratarConflito(ExcecaoConflitoNegocio erro) {
        return problema(HttpStatus.CONFLICT, "CONFLITO_NEGOCIO",
                mensagem(erro, "A operação conflita com o estado atual do recurso."), null);
    }

    @ExceptionHandler(ExcecaoRecursoNaoEncontrado.class)
    public ResponseEntity<ProblemDetail> tratarNaoEncontrado(ExcecaoRecursoNaoEncontrado erro) {
        return problema(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO",
                mensagem(erro, "Recurso não encontrado."), null);
    }

    @ExceptionHandler(ExcecaoServicoExternoIndisponivel.class)
    public ResponseEntity<ProblemDetail> tratarCatalogoExternoIndisponivel(
            ExcecaoServicoExternoIndisponivel erro) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "CATALOGO_INDISPONIVEL",
                "O catálogo externo está temporariamente indisponível.", erro);
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            ObjectOptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class
    })
    public ResponseEntity<ProblemDetail> tratarConflitoDePersistencia(RuntimeException erro) {
        return problema(HttpStatus.CONFLICT, "CONFLITO_DADOS",
                "A operação não pôde ser concluída devido a um conflito de dados.", erro);
    }

    @ExceptionHandler({DataAccessException.class, CannotCreateTransactionException.class})
    public ResponseEntity<ProblemDetail> tratarBancoIndisponivel(RuntimeException erro) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "BANCO_INDISPONIVEL",
                "O serviço de dados está temporariamente indisponível. Tente novamente mais tarde.", erro);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> tratarInesperado(Exception erro) {
        if (erro instanceof org.springframework.security.access.AccessDeniedException) {
            return responderAcessoNegado("ACESSO_NEGADO", "Acesso não autorizado.");
        }
        if (erro instanceof org.springframework.security.core.AuthenticationException) {
            return problema(HttpStatus.UNAUTHORIZED, "AUTENTICACAO_NECESSARIA", "Entre na sua conta para continuar.", null);
        }
        if (erro instanceof org.springframework.http.converter.HttpMessageNotReadableException) {
            return problema(HttpStatus.BAD_REQUEST, "CORPO_INVALIDO", "Verifique os dados da requisição.", null);
        }
        if (erro instanceof org.springframework.web.servlet.resource.NoResourceFoundException) {
            return problema(HttpStatus.NOT_FOUND, "RECURSO_ESTATICO_NAO_ENCONTRADO",
                    "O recurso solicitado não foi encontrado.", erro);
        }
        if (erro instanceof ErrorResponse erroHttp && erroHttp.getStatusCode().is4xxClientError()) {
            var status = HttpStatus.valueOf(erroHttp.getStatusCode().value());
            return problema(status, "HTTP_" + status.value(), "Não foi possível atender esta requisição.", null);
        }
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "FALHA_INTERNA",
                "Não foi possível concluir a operação. Tente novamente mais tarde.", erro);
    }

    /** Compartilha o formato HTTP sem depender de exceções dos módulos de negócio. */
    public ResponseEntity<ProblemDetail> responderAcessoNegado(String codigo, String mensagem) {
        return problema(HttpStatus.FORBIDDEN, codigo, mensagem, null);
    }

    /** Formato comum para recusas controladas por uma feature, sem dados internos. */
    public ResponseEntity<ProblemDetail> responderProblema(HttpStatus status, String codigo, String mensagem) {
        return problema(status, codigo, mensagem, null);
    }

    private ResponseEntity<ProblemDetail> problema(HttpStatus status, String codigo,
            String mensagem, Throwable erro) {
        String id = UUID.randomUUID().toString();
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes contexto) {
            id = ContextoErroHttp.identificar(contexto.getRequest());
            ContextoErroHttp.classificar(contexto.getRequest(), codigo, erro);
        }
        var problema = ProblemDetail.forStatusAndDetail(status, mensagem);
        problema.setType(URI.create("urn:biblioteca:erro:" + codigo.toLowerCase(java.util.Locale.ROOT)));
        problema.setProperty("codigo", codigo);
        problema.setProperty("eventoId", id);
        // Preserva clientes existentes que leem corpo.mensagem.
        problema.setProperty("mensagem", mensagem);
        return ResponseEntity.status(status).header("Cache-Control", "no-store")
                .header("X-Request-Id", id).body(problema);
    }

    private String mensagem(RuntimeException erro, String padrao) {
        String mensagem = erro.getMessage();
        return mensagem == null || mensagem.isBlank() ? padrao : mensagem;
    }
}
