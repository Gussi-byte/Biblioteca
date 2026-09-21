package com.library.demo.shared.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>>
            tratarErroDeValidacao(
                    IllegalArgumentException erro
            ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(
                    Map.of(
                        "mensagem",
                        erro.getMessage()
                    )
                );
    }
}