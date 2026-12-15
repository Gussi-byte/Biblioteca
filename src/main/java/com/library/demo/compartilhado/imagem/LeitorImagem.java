package com.library.demo.compartilhado.imagem;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Inspeciona antes de decodificar; não normaliza, persiste ou traduz falhas para HTTP. */
public final class LeitorImagem {
    private LeitorImagem() {}

    public static BufferedImage decodificar(InputStream origem, PoliticaLeituraImagem politica)
            throws IOException {
        return comLeitor(origem, politica, leitor -> {
            BufferedImage imagem = leitor.read(0);
            if (imagem == null) throw new ImagemInvalidaException(Motivo.CONTEUDO);
            return imagem;
        });
    }

    /** Não decodifica pixels: o armazenamento pode exigir uma segunda validação mais restrita. */
    public static void validarCabecalho(InputStream origem, PoliticaLeituraImagem politica)
            throws IOException {
        comLeitor(origem, politica, leitor -> Boolean.TRUE);
    }

    private static <T> T comLeitor(InputStream origem, PoliticaLeituraImagem politica,
            OperacaoLeitura<T> operacao) throws IOException {
        try (ImageInputStream fluxo = ImageIO.createImageInputStream(origem)) {
            if (fluxo == null) throw new ImagemInvalidaException(Motivo.CONTEUDO);
            var leitores = ImageIO.getImageReaders(fluxo);
            if (!leitores.hasNext()) throw new ImagemInvalidaException(Motivo.CONTEUDO);
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(fluxo, true, true);
                String formato = leitor.getFormatName();
                if (formato == null || !politica.formatosPermitidos().contains(formato.toLowerCase(Locale.ROOT))) {
                    throw new ImagemInvalidaException(Motivo.FORMATO);
                }
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                if (largura < 1 || altura < 1
                        || largura > politica.dimensaoMaxima() || altura > politica.dimensaoMaxima()
                        || (long) largura * altura > politica.pixelsMaximos()) {
                    throw new ImagemInvalidaException(Motivo.DIMENSOES);
                }
                return operacao.aplicar(leitor);
            } finally {
                leitor.dispose();
            }
        }
    }

    @FunctionalInterface
    private interface OperacaoLeitura<T> {
        T aplicar(ImageReader leitor) throws IOException;
    }

    public enum Motivo { CONTEUDO, FORMATO, DIMENSOES }

    /** Motivo técnico fechado; cada consumidor mantém sua mensagem e seu tipo de erro. */
    public static final class ImagemInvalidaException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final Motivo motivo;

        private ImagemInvalidaException(Motivo motivo) {
            super("Imagem inválida: " + motivo);
            this.motivo = motivo;
        }

        public Motivo motivo() { return motivo; }
    }
}
