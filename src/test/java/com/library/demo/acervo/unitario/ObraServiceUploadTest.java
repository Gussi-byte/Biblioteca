package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.library.demo.acervo.capa.ArmazenamentoCapaService;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.catalogo.persistencia.AutorRepository;
import com.library.demo.catalogo.persistencia.CategoriaRepository;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;

/** Confere imagens permitidas, gravação de obras e limpeza de arquivos após falhas. */
@ExtendWith(MockitoExtension.class)
class ObraServiceUploadTest {

        @Mock
        ObraRepository obras;
        @Mock
        AutorRepository autores;
        @Mock
        CategoriaRepository categorias;
        @Mock
        EmprestimoRepository emprestimos;
        @Mock
        ReservaRepository reservas;
        @Mock
        ServicoBibliotecaAtual bibliotecaAtual;
        @Mock
        SincronizadorAcervoLegado estruturaAcervo;
        @Mock
        Biblioteca biblioteca;
        @TempDir
        Path temporario;

        @AfterEach
        void limparSincronizacao() {
                if (TransactionSynchronizationManager.isSynchronizationActive())
                        TransactionSynchronizationManager.clearSynchronization();
        }

        @Test
        void deveUsarNomeSeguroERemoverArquivoSeTransacaoFalhar() throws Exception {
                ObraService service = service();
                Obra obra = new Obra();
                obra.setTitulo("Obra");
                MockMultipartFile capa = new MockMultipartFile(
                                "arquivoCapa", "../../capa.png", "image/png", pngValido());
                when(obras.save(any(Obra.class))).thenAnswer(chamada -> chamada.getArgument(0));
                TransactionSynchronizationManager.initSynchronization();

                service.salvarComRelacionamentos(obra, null, null, capa);

                assertFalse(obra.getNomeArquivoCapa().contains("capa"));
                Path armazenada = temporario.resolve(obra.getNomeArquivoCapa());
                assertTrue(Files.isRegularFile(armazenada));
                for (TransactionSynchronization sincronizacao : TransactionSynchronizationManager.getSynchronizations())
                        sincronizacao.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
                assertFalse(Files.exists(armazenada));
        }

        @Test
        void deveRecusarArquivoQueNaoSejaImagemPermitida() {
                ObraService service = service();
                Obra obra = new Obra();
                obra.setTitulo("Obra");
                MockMultipartFile arquivo = new MockMultipartFile(
                                "arquivoCapa", "pagina.html", "text/html", "<script></script>".getBytes());

                assertThrows(IllegalArgumentException.class,
                                () -> service.salvarComRelacionamentos(obra, null, null, arquivo));
        }

        @Test
        void deveRecusarBytesInvalidosMesmoComMimeEExtensaoDeImagem() {
                ObraService service = service();
                Obra obra = new Obra();
                obra.setTitulo("Obra");
                MockMultipartFile arquivo = new MockMultipartFile(
                                "arquivoCapa",
                                "capa.png",
                                "image/png",
                                new byte[] { 1, 2, 3 });

                assertThrows(IllegalArgumentException.class,
                                () -> service.salvarComRelacionamentos(
                                                obra, null, null, arquivo));
        }

        @Test
        void deveReutilizarRelacionamentosExistentesAoSalvar() {
                ObraService service = service();
                Obra obra = new Obra();
                Autor autor = new Autor("Machado de Assis");
                Categoria categoria = new Categoria();
                categoria.setNome("Romance");

                when(autores.findByNomeIgnoreCase("Machado de Assis"))
                                .thenReturn(Optional.of(autor));
                when(categorias.findByNomeIgnoreCase("Romance"))
                                .thenReturn(Optional.of(categoria));
                when(obras.save(obra)).thenReturn(obra);

                service.salvarComRelacionamentos(
                                obra,
                                " Machado de Assis, Machado de Assis ",
                                " Romance, Romance ",
                                null);

                assertEquals(1, obra.getAutores().size());
                assertEquals(1, obra.getCategorias().size());
                assertSame(autor, obra.getAutores().getFirst());
                assertSame(categoria, obra.getCategorias().getFirst());
                verify(estruturaAcervo).criarPara(obra);
        }

        @Test
        void deveAplicarMesmaResolucaoDeRelacionamentosAoAtualizar() {
                ObraService service = service();
                Obra existente = new Obra();
                Obra novosDados = new Obra();
                novosDados.setTitulo("Título atualizado");
                Autor autor = new Autor("Clarice Lispector");
                Categoria categoria = new Categoria();
                categoria.setNome("Literatura");

                when(obras.findByIdAndBibliotecaId(1L, 1L))
                                .thenReturn(Optional.of(existente));
                when(autores.findByNomeIgnoreCase("Clarice Lispector"))
                                .thenReturn(Optional.of(autor));
                when(categorias.findByNomeIgnoreCase("Literatura"))
                                .thenReturn(Optional.of(categoria));
                when(obras.save(existente)).thenReturn(existente);

                Obra resultado = service.atualizarComRelacionamentos(
                                1L, novosDados, "Clarice Lispector", "Literatura", null);

                assertSame(existente, resultado);
                assertEquals("Título atualizado", resultado.getTitulo());
                assertSame(autor, resultado.getAutores().getFirst());
                assertSame(categoria, resultado.getCategorias().getFirst());
                verify(estruturaAcervo).sincronizarCom(existente);
        }

        @Test
        void deveExcluirObraSemHistorico() {
                ObraService service = service();
                Obra obra = new Obra();
                obra.setId(1L);
                obra.setTitulo("Obra sem histórico");

                when(obras.findByIdAndBibliotecaIdForUpdate(1L, 1L))
                                .thenReturn(Optional.of(obra));

                service.deletar(1L);

                verify(obras).delete(obra);
                verify(obras).flush();
        }

        @Test
        void deveExplicarQuandoHistoricoImpedeExclusao() {
                ObraService service = service();
                Obra obra = new Obra();
                obra.setId(1L);
                obra.setTitulo("Obra com histórico");

                when(obras.findByIdAndBibliotecaIdForUpdate(1L, 1L))
                                .thenReturn(Optional.of(obra));
                when(emprestimos.existsByObraId(1L)).thenReturn(true);
                when(reservas.existsByObraId(1L)).thenReturn(true);

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class,
                                () -> service.deletar(1L));

                assertEquals(
                                "Esta obra possui histórico de empréstimos e reservas e não pode ser excluída.",
                                erro.getMessage());
                verify(obras, never()).delete(any(Obra.class));
                verify(obras, never()).flush();
        }

        @Test
        void cadastroDeveRecusarEntidadeComIdentidadeAntesDePersistirOuSalvarCapa() throws Exception {
                ObraService service = service();
                Obra obra = new Obra();
                obra.setId(42L);
                var capa = new MockMultipartFile("arquivoCapa", "capa.png", "image/png", pngValido());

                assertThrows(IllegalArgumentException.class,
                                () -> service.salvarComRelacionamentos(obra, null, null, capa));

                verify(obras, never()).save(any(Obra.class));
                verify(estruturaAcervo, never()).criarPara(any(Obra.class));
                try (var arquivos = Files.list(temporario)) {
                        assertEquals(0L, arquivos.count());
                }
        }

        private ObraService service() {
                PropriedadesUpload propriedades = new PropriedadesUpload();
                propriedades.setDiretorio(temporario);
                lenient().when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                lenient().when(biblioteca.getId()).thenReturn(1L);
                return new ObraService(
                                obras,
                                autores,
                                categorias,
                                emprestimos,
                                reservas,
                                new ArmazenamentoCapaService(propriedades),
                                bibliotecaAtual,
                                estruturaAcervo);
        }

        private byte[] pngValido() throws Exception {
                BufferedImage imagem = new BufferedImage(
                                2, 2, BufferedImage.TYPE_INT_ARGB);
                try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
                        ImageIO.write(imagem, "png", saida);
                        return saida.toByteArray();
                }
        }
}
