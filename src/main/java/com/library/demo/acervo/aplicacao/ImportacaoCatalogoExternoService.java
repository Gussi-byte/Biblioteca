package com.library.demo.acervo.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoExternoService;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;

/** Obtém dados confirmados do provedor antes de iniciar a transação local. */
@Service
public class ImportacaoCatalogoExternoService {

    private final ConsultaCatalogoExternoService catalogoExterno;
    private final PersistenciaImportacaoCatalogoExternoService persistencia;

    public ImportacaoCatalogoExternoService(
            ConsultaCatalogoExternoService catalogoExterno,
            PersistenciaImportacaoCatalogoExternoService persistencia) {
        this.catalogoExterno = catalogoExterno;
        this.persistencia = persistencia;
    }

    public Obra importarOpenLibrary(
            String obraExternaId,
            String edicaoExternaId,
            Obra dadosEditaveis,
            String autoresNomes,
            String categoriasNomes,
            MultipartFile arquivoCapa,
            ItemAcervoCriacaoRequest dadosLocais) {
        ObraExternaDetalheResponse obraExterna =
                catalogoExterno.detalhar(obraExternaId);
        EdicaoExternaResumoResponse edicaoExterna =
                catalogoExterno.detalharEdicao(
                        obraExternaId,
                        edicaoExternaId);
        CapaExternaResponse capaExterna = arquivoCapa != null
                && !arquivoCapa.isEmpty()
                ? null
                : baixarCapaDisponivel(obraExterna, edicaoExterna);

        return persistencia.importarOpenLibrary(
                obraExterna,
                edicaoExterna,
                capaExterna,
                dadosEditaveis,
                autoresNomes,
                categoriasNomes,
                arquivoCapa,
                dadosLocais);
    }

    private CapaExternaResponse baixarCapaDisponivel(
            ObraExternaDetalheResponse obra,
            EdicaoExternaResumoResponse edicao) {
        String identificador = edicao.identificadorCapa() == null
                || edicao.identificadorCapa().isBlank()
                ? obra.identificadorCapa()
                : edicao.identificadorCapa();
        return identificador == null || identificador.isBlank()
                ? null
                : catalogoExterno.baixarCapa(identificador);
    }
}
