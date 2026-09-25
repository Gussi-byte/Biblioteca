package com.library.demo.shared.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Padroniza exceções de validação, conflito e recurso ausente em respostas JSON
 * com status HTTP coerente para todos os endpoints.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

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

    @ExceptionHandler(ConflitoNegocioException.class)
    public ResponseEntity<Map<String, String>> tratarConflito(ConflitoNegocioException erro) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(resposta(erro, "A operação conflita com o estado atual do recurso."));
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> tratarNaoEncontrado(RecursoNaoEncontradoException erro) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(resposta(erro, "Recurso não encontrado."));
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
