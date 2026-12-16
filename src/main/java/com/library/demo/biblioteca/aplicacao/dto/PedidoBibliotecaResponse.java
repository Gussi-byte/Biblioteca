package com.library.demo.biblioteca.aplicacao.dto;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import com.library.demo.biblioteca.dominio.*;

/** Snapshot do pedido. A identidade do solicitante só aparece na consulta administrativa. */
public record PedidoBibliotecaResponse(UUID id, UUID chaveEnvio, EstadoSolicitacaoBiblioteca estado, Instant criadoEm,
        Instant expiraEm, Instant decididoEm, String motivo, Long bibliotecaId, String bibliotecaSlug,
        String nome, VisibilidadeBiblioteca visibilidade, String descricao, String pais, String cidade,
        String regiao, String endereco, List<Horario> horarios, boolean temImagem,
        String solicitante, String emailSolicitante, CategoriaRecusaBiblioteca categoriaRecusa) {
    public record Horario(int dia, LocalTime inicio, LocalTime fim) { }
    public record Situacao(boolean podeSolicitar, PedidoBibliotecaResponse pedido) { }
    public record Pagina(List<PedidoBibliotecaResponse> itens, int pagina, int paginas,
            long total, long pendentes) { }
}
