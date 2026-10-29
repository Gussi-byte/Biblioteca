package com.library.demo.compartilhado.web;

import java.util.Map;

import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<Map<String, String>> tratarCamposInvalidos(
            MethodArgumentNotValidException erro) {
        String mensagem = erro.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(campo -> campo.getDefaultMessage())
                .filter(texto -> texto != null && !texto.isBlank())
                .findFirst()
                .orElse("Verifique os campos informados.");

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("mensagem", mensagem));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> tratarErroDeValidacao(
            IllegalArgumentException erro) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(resposta(erro, "Requisição inválida."));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> tratarParametroDeUrlInvalido() {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("mensagem", "Parâmetro de URL inválido."));
    }

    @ExceptionHandler(ExcecaoConflitoNegocio.class)
    public ResponseEntity<Map<String, String>> tratarConflito(ExcecaoConflitoNegocio erro) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(resposta(erro, "A operação conflita com o estado atual do recurso."));
    }

    @ExceptionHandler(ExcecaoRecursoNaoEncontrado.class)
    public ResponseEntity<Map<String, String>> tratarNaoEncontrado(ExcecaoRecursoNaoEncontrado erro) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(resposta(erro, "Recurso não encontrado."));
    }

    @ExceptionHandler(ExcecaoServicoExternoIndisponivel.class)
    public ResponseEntity<Map<String, String>> tratarCatalogoExternoIndisponivel(
            ExcecaoServicoExternoIndisponivel erro) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(resposta(
                        erro,
                        "O catálogo externo está temporariamente indisponível."));
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            ObjectOptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, String>> tratarConflitoDePersistencia(RuntimeException erro) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("mensagem", "A operação não pôde ser concluída devido a um conflito de dados."));
    }

    private Map<String, String> resposta(RuntimeException erro, String padrao) {
        String mensagem = erro.getMessage();
        return Map.of("mensagem", mensagem == null || mensagem.isBlank() ? padrao : mensagem);
    }
}
