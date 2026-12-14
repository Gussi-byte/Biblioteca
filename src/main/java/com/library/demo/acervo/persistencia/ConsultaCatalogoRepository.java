package com.library.demo.acervo.persistencia;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import com.library.demo.acervo.dominio.ConsultaCatalogo;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.catalogo.dominio.TipoObra;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/** Consultas limitadas; coleções são carregadas em lote após o recorte SQL. */
@Repository
public class ConsultaCatalogoRepository {
    private final EntityManager entidades;

    public ConsultaCatalogoRepository(EntityManager entidades) {
        this.entidades = entidades;
    }

    public Page<Obra> consultar(Long bibliotecaId, ConsultaCatalogo filtro) {
        var parametros = new HashMap<String, Object>();
        parametros.put("biblioteca", bibliotecaId);
        var condicoes = new ArrayList<String>();
        condicoes.add("o.biblioteca.id = :biblioteca");
        if (!filtro.termo().isEmpty()) {
            parametros.put("busca", "%" + filtro.termo().replace("!", "!!")
                    .replace("%", "!%").replace("_", "!_") + "%");
            String titulo = normalizar("o.titulo") + " like :busca escape '!'";
            String autor = "exists (select a.id from o.autores a where "
                    + normalizar("a.nome") + " like :busca escape '!')";
            String assunto = "exists (select c.id from o.categorias c where "
                    + normalizar("c.nome") + " like :busca escape '!')";
            condicoes.add(switch (filtro.campo()) {
                case "titulo" -> titulo;
                case "autor" -> autor;
                case "assunto" -> assunto;
                case "ano" -> "cast(o.anoPublicacao as string) like :busca escape '!'";
                default -> "(" + titulo + " or " + autor + " or " + assunto + " or "
                        + normalizar("o.isbn") + " like :busca escape '!' or "
                        + "cast(o.anoPublicacao as string) like :busca escape '!')";
            });
        }
        if (!filtro.tipos().isEmpty()) {
            condicoes.add("o.tipo in :tipos");
            parametros.put("tipos", filtro.tipos());
        }
        if (!filtro.periodos().isEmpty()) {
            condicoes.add("(" + String.join(" or ", filtro.periodos().stream().map(periodo -> switch (periodo) {
                case "2020+" -> "o.anoPublicacao >= 2020";
                case "2010-2019" -> "o.anoPublicacao between 2010 and 2019";
                case "2000-2009" -> "o.anoPublicacao between 2000 and 2009";
                default -> "o.anoPublicacao < 2000";
            }).toList()) + ")");
        }
        if (!filtro.categorias().isEmpty()) {
            condicoes.add("exists (select c.id from o.categorias c where "
                    + normalizar("c.nome") + " in :categorias)");
            parametros.put("categorias", filtro.categorias());
        }
        String recorte = " from Obra o where " + String.join(" and ", condicoes);
        long total = preparar("select count(o)" + recorte, Long.class, parametros).getSingleResult();
        int pagina = (int) Math.min(filtro.pagina(), Math.max(0L, (total - 1) / filtro.tamanho()));
        String titulo = normalizar("o.titulo");
        String ordem = switch (filtro.ordem()) {
            case "autor" -> "(select min(" + normalizar("a.nome")
                    + ") from Obra outra join outra.autores a where outra.id=o.id) asc nulls last, " + titulo;
            case "recentes" -> "o.anoPublicacao desc nulls last, " + titulo;
            case "antigos" -> "o.anoPublicacao asc nulls last, " + titulo;
            default -> titulo;
        };
        List<Obra> itens = total == 0 ? List.of()
                : preparar("select o" + recorte + " order by " + ordem + ", o.id", Obra.class, parametros)
                        .setFirstResult(pagina * filtro.tamanho()).setMaxResults(filtro.tamanho()).getResultList();
        return new PageImpl<>(itens, PageRequest.of(pagina, filtro.tamanho()), total);
    }

    public ContagensCatalogo filtros(Long bibliotecaId, int pagina, int tamanho) {
        var parametros = Map.<String, Object>of("biblioteca", bibliotecaId);
        var tipos = new LinkedHashMap<String, Long>();
        for (TipoObra tipo : TipoObra.values()) tipos.put(tipo.name(), 0L);
        preparar("select o.tipo, count(o) from Obra o where o.biblioteca.id=:biblioteca group by o.tipo",
                Object[].class, parametros).getResultList()
                .forEach(linha -> tipos.put(((TipoObra) linha[0]).name(), numero(linha[1])));
        Object[] faixas = preparar("""
                select sum(case when o.anoPublicacao >= 2020 then 1 else 0 end),
                       sum(case when o.anoPublicacao between 2010 and 2019 then 1 else 0 end),
                       sum(case when o.anoPublicacao between 2000 and 2009 then 1 else 0 end),
                       sum(case when o.anoPublicacao < 2000 then 1 else 0 end)
                from Obra o where o.biblioteca.id=:biblioteca
                """, Object[].class, parametros).getSingleResult();
        var periodos = new LinkedHashMap<String, Long>();
        var nomes = List.of("2020+", "2010-2019", "2000-2009", "antes-2000");
        for (int i = 0; i < nomes.size(); i++) periodos.put(nomes.get(i), numero(faixas[i]));
        String categoria = normalizar("c.nome");
        String recorte = " from Obra o join o.categorias c where o.biblioteca.id=:biblioteca";
        long total = preparar("select count(distinct " + categoria + ")" + recorte, Long.class, parametros)
                .getSingleResult();
        int atual = (int) Math.min(pagina, Math.max(0L, (total - 1) / tamanho));
        var categorias = preparar("select min(c.nome), count(distinct o.id)" + recorte
                + " group by " + categoria + " order by " + categoria, Object[].class, parametros)
                .setFirstResult(atual * tamanho).setMaxResults(tamanho).getResultList().stream()
                .map(linha -> new ContagensCatalogo.Categoria((String) linha[0], numero(linha[1]))).toList();
        return new ContagensCatalogo(tipos, periodos, categorias, atual, tamanho, total,
                (atual + 1L) * tamanho < total);
    }

    private <T> TypedQuery<T> preparar(String hql, Class<T> tipo, Map<String, Object> parametros) {
        var query = entidades.createQuery(hql, tipo).setHint("jakarta.persistence.query.timeout", 3000);
        parametros.forEach(query::setParameter);
        return query;
    }

    private static long numero(Object valor) {
        return valor == null ? 0 : ((Number) valor).longValue();
    }

    /** Caminhos abaixo são constantes internas, nunca nomes recebidos pela API. */
    private static String normalizar(String campo) {
        return "cast(function('translate', lower(coalesce(" + campo + ",'')), "
                + "'áàâãäéèêëíìîïóòôõöúùûüç\u0300\u0301\u0302\u0303\u0308\u0327', "
                + "'aaaaaeeeeiiiiooooouuuuc') as string)";
    }
}
