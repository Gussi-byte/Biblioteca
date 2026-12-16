package com.library.demo.preferencia.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.preferencia.aplicacao.dto.IdentidadeVisualAtualizacaoRequest;
import com.library.demo.preferencia.aplicacao.dto.ImagemMarcaAtualizacaoRequest;
import com.library.demo.preferencia.dominio.ImagemMarca;
import com.library.demo.preferencia.persistencia.ImagemMarcaRepository;
import com.library.demo.preferencia.aplicacao.IdentidadeVisualService;

/**
 * Confere os arquivos e as regras da identidade visual usando diretórios
 * temporários.
 */
@ExtendWith(MockitoExtension.class)
class IdentidadeVisualServiceTest {

        @Mock
        private ImagemMarcaRepository imagens;

        @Mock
        private ServicoBibliotecaAtual bibliotecaAtual;

        @Mock
        private Biblioteca biblioteca;

        @TempDir
        private Path diretorioTemporario;

        private IdentidadeVisualService service;

        @BeforeEach
        void configurarService() {
                PropriedadesUpload propriedades = new PropriedadesUpload();
                propriedades.setDiretorio(diretorioTemporario);
                service = new IdentidadeVisualService(
                                imagens,
                                bibliotecaAtual,
                                propriedades);
        }

        @Test
        void deveUsarLogoGenericaAntesDaPrimeiraConfiguracao() {
                configurarBibliotecaAtual();
                when(biblioteca.getSlug()).thenReturn(Biblioteca.SLUG_PADRAO);
                when(imagens.findAllByBiblioteca_Id(1L)).thenReturn(List.of());

                var resposta = service.obter();

                assertEquals(1, resposta.imagens().size());
                assertEquals("/img/logo_generica.png", resposta.cabecalhoPublico().url());
                assertEquals("/img/logo_generica.png", resposta.menuAdministrativo().url());
                assertEquals("/img/logo_generica.png", resposta.paginasAcesso().url());
                assertEquals("/img/logo_generica.png", resposta.rodapePublico().url());
                assertFalse(resposta.imagens().getFirst().removivel());
        }

        @Test
        void deveSubstituirLogosPadraoLegadasPelaGenerica() {
                configurarBibliotecaAtual();
                when(biblioteca.getSlug()).thenReturn(Biblioteca.SLUG_PADRAO);
                ImagemMarca municipal = imagemPadraoLegada(
                                "municipal", "/img/logo.png", "standard", null);
                ImagemMarca digital = imagemPadraoLegada(
                                "digital", "/img/logo_digital.png", null, "standard");
                when(imagens.findAllByBiblioteca_Id(1L))
                                .thenReturn(List.of(municipal, digital));

                var resposta = service.obter();

                assertEquals(1, resposta.imagens().size());
                assertEquals("generica", resposta.imagens().getFirst().id());
                assertEquals("/img/logo_generica.png", resposta.cabecalhoPublico().url());
                assertEquals("/img/logo_generica.png", resposta.menuAdministrativo().url());
        }

        @Test
        void deveSalvarImagemPersonalizadaEAtribuirAoCabecalho() throws Exception {
                configurarBibliotecaAtual();
                when(imagens.findAllByBiblioteca_Id(1L)).thenReturn(List.of());
                when(imagens.saveAll(anyList())).thenAnswer(invocacao -> invocacao.getArgument(0));
                var dadosImagem = imagem("imagem-personalizada", "standard", null);
                var arquivo = new MockMultipartFile(
                                "arquivo_imagem-personalizada",
                                "marca.png",
                                "image/png",
                                new byte[] {
                                                (byte) 0x89, 0x50, 0x4e, 0x47,
                                                0x0d, 0x0a, 0x1a, 0x0a,
                                                0x00, 0x00, 0x00, 0x00
                                });

                var resposta = service.atualizar(
                                new IdentidadeVisualAtualizacaoRequest(List.of(dadosImagem)),
                                Map.of("imagem-personalizada", arquivo));

                assertTrue(resposta.cabecalhoPublico().url().startsWith("/uploads/branding/1/"));
                try (var arquivos = Files.list(
                                diretorioTemporario.resolve("branding").resolve("1"))) {
                        assertEquals(1, arquivos.count());
                }
                verify(imagens).saveAll(anyList());
        }

        @Test
        void naoDeveAceitarDuasImagensNoMesmoDestino() {
                var primeira = imagem("primeira", "standard", null);
                var segunda = imagem("segunda", "compact", null);

                var erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.atualizar(
                                                new IdentidadeVisualAtualizacaoRequest(List.of(primeira, segunda)),
                                                Map.of()));

                assertEquals("Cada área aceita somente uma imagem ativa.", erro.getMessage());
        }

        @Test
        void naoDeveAceitarIdsDuplicadosDepoisDaNormalizacao() {
                var primeira = imagem("imagem", "standard", null);
                var segunda = imagem(" imagem ", null, "compact");

                var erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.atualizar(
                                                new IdentidadeVisualAtualizacaoRequest(List.of(primeira, segunda)),
                                                Map.of()));

                assertEquals("A galeria contém imagens duplicadas.", erro.getMessage());
        }

        @Test
        void naoDeveConfiarSomenteNoTipoMimeDoUpload() {
                configurarBibliotecaAtual();
                var arquivo = new MockMultipartFile(
                                "arquivo_imagem-personalizada",
                                "marca.png",
                                "image/png",
                                "isto nao e uma imagem".getBytes());

                var erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.atualizar(
                                                new IdentidadeVisualAtualizacaoRequest(List.of(
                                                                imagem("imagem-personalizada", "standard", null))),
                                                Map.of("imagem-personalizada", arquivo)));

                assertEquals(
                                "O conteúdo do arquivo não corresponde a uma imagem válida.",
                                erro.getMessage());
        }

        @Test
        void deveUsarPlaceholderNaNovaBibliotecaInclusiveParaGenericaPersistida() {
                configurarBibliotecaAtual();
                when(biblioteca.getSlug()).thenReturn("nova-biblioteca");
                var generica = ImagemMarca.logoGenericaPadrao();
                when(imagens.findAllByBiblioteca_Id(1L)).thenReturn(List.of(generica));
                var resposta = service.obter();
                assertEquals("/img/placeholder.png", resposta.cabecalhoPublico().url());
                assertEquals("/img/placeholder.png", resposta.menuAdministrativo().url());
                assertEquals("/img/placeholder.png", resposta.paginasAcesso().url());
                assertEquals("/img/placeholder.png", resposta.rodapePublico().url());
                assertEquals("/img/placeholder.png", resposta.imagens().getFirst().url());
                assertEquals("/img/logo_generica.png", generica.getUrl());
        }

        @Test
        void devePreservarMarcaPersonalizadaComPlaceholderNosDestinosSemMarca() {
                configurarBibliotecaAtual();
                when(biblioteca.getSlug()).thenReturn("nova-biblioteca");
                var personalizada = new ImagemMarca(biblioteca, "marca-propria");
                personalizada.atualizar("Marca própria", "/uploads/branding/1/marca.png", null,
                        "Minha marca", "none", "free", null, true, "standard", null, null, null);
                when(imagens.findAllByBiblioteca_Id(1L)).thenReturn(List.of(personalizada));
                var resposta = service.obter();
                assertEquals("/uploads/branding/1/marca.png", resposta.cabecalhoPublico().url());
                assertEquals("/img/placeholder.png", resposta.menuAdministrativo().url());
        }

        private ImagemMarcaAtualizacaoRequest imagem(
                        String id,
                        String cabecalho,
                        String menu) {
                return new ImagemMarcaAtualizacaoRequest(
                                id,
                                "Imagem " + id,
                                "Descrição",
                                "none",
                                "horizontal",
                                "1200 × 400 px",
                                null,
                                cabecalho,
                                menu,
                                null,
                                null);
        }

        private ImagemMarca imagemPadraoLegada(
                        String id,
                        String url,
                        String cabecalho,
                        String menu) {
                ImagemMarca imagem = new ImagemMarca(biblioteca, id);
                imagem.atualizar(
                                "Logo antiga",
                                url,
                                id,
                                "Logo antiga",
                                "none",
                                "free",
                                "Imagem padrão do sistema",
                                false,
                                cabecalho,
                                menu,
                                menu,
                                cabecalho);
                return imagem;
        }

        private void configurarBibliotecaAtual() {
                when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                when(biblioteca.getId()).thenReturn(1L);
        }
}
