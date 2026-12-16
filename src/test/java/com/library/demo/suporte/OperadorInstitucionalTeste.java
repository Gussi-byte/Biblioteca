package com.library.demo.suporte;

import org.springframework.jdbc.core.JdbcTemplate;

/** Fixture explícita: autoridade na sessão não substitui conta e vínculo no banco sintético. */
public final class OperadorInstitucionalTeste {
    private OperadorInstitucionalTeste() { }
    public static void garantir(JdbcTemplate jdbc, String email, String perfil) {
        if (jdbc.queryForObject("select count(*) from usuarios where email = ?", Long.class, email) == 0) {
            jdbc.update("insert into usuarios(nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em) values (?,?,'hash-sintetico',?,true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", email, email, perfil);
        }
        Long usuario = jdbc.queryForObject("select id from usuarios where email = ?", Long.class, email);
        Long biblioteca = jdbc.queryForObject("select id from bibliotecas where slug = 'biblioteca-municipal'", Long.class);
        if (jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ? and biblioteca_id = ?", Long.class, usuario, biblioteca) == 0) {
            jdbc.update("insert into usuario_biblioteca(usuario_id,biblioteca_id,perfil,ativo,criado_em,atualizado_em) values (?,?,?,true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", usuario, biblioteca, perfil);
        }
    }
}
