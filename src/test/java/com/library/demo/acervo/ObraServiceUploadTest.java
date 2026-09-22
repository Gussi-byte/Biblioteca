package com.library.demo.acervo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.repository.AutorRepository;
import com.library.demo.acervo.repository.CategoriaRepository;
import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.acervo.service.ObraService;
import com.library.demo.config.UploadProperties;

@ExtendWith(MockitoExtension.class)
class ObraServiceUploadTest {

    @Mock ObraRepository obras;
    @Mock AutorRepository autores;
    @Mock CategoriaRepository categorias;
    @TempDir Path temporario;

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
                "arquivoCapa", "../../capa.png", "image/png", new byte[] { 1, 2, 3 });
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

    private ObraService service() {
        UploadProperties propriedades = new UploadProperties();
        propriedades.setDiretorio(temporario);
        return new ObraService(obras, autores, categorias, propriedades);
    }
}
