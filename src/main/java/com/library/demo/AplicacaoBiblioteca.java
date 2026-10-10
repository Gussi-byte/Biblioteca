package com.library.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Ponto de entrada da aplicação e raiz da configuração automática do Spring. */
@SpringBootApplication
public class AplicacaoBiblioteca {

    public static void main(String[] argumentos) {
        SpringApplication.run(AplicacaoBiblioteca.class, argumentos);
    }
}
