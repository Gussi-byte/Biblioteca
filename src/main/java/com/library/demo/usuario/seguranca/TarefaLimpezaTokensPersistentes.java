package com.library.demo.usuario.seguranca;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.library.demo.configuracao.PropriedadesRememberMe;

/** Remove tokens vencidos que nao voltariam a ser invalidados durante um login. */
@Component
public class TarefaLimpezaTokensPersistentes {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(TarefaLimpezaTokensPersistentes.class);

    private final JdbcTemplate jdbc;
    private final PropriedadesRememberMe propriedades;

    public TarefaLimpezaTokensPersistentes(
            JdbcTemplate jdbc,
            PropriedadesRememberMe propriedades) {
        this.jdbc = jdbc;
        this.propriedades = propriedades;
    }

    @Scheduled(fixedDelayString =
            "${biblioteca.seguranca.remember-me.limpeza-ms:86400000}")
    public void executar() {
        int removidos = removerExpirados();
        if (removidos > 0) {
            LOGGER.info("Removidos {} token(s) Remember-Me expirado(s).", removidos);
        }
    }

    public int removerExpirados() {
        Instant limite = Instant.now()
                .minus(propriedades.getValidadeDias(), ChronoUnit.DAYS);
        return jdbc.update(
                "DELETE FROM persistent_logins WHERE last_used < ?",
                Timestamp.from(limite));
    }
}
