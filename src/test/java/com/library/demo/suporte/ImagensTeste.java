package com.library.demo.suporte;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;

import javax.imageio.ImageIO;

/** Imagens pequenas e cabeçalhos sintéticos para testar limites sem alocar milhões de pixels. */
public final class ImagensTeste {
    private ImagensTeste() {}

    public static byte[] imagem(String formato, int largura, int altura) throws IOException {
        var imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        try (var bytes = new ByteArrayOutputStream()) {
            if (!ImageIO.write(imagem, formato, bytes)) {
                throw new IOException("Formato sintético indisponível.");
            }
            return bytes.toByteArray();
        }
    }

    /** Altera apenas o IHDR; serve para inspeção/rejeição antes da decodificação. */
    public static byte[] cabecalhoPng(int largura, int altura) throws IOException {
        byte[] bytes = imagem("png", 1, 1);
        ByteBuffer.wrap(bytes).putInt(16, largura).putInt(20, altura);
        var crc = new CRC32();
        crc.update(bytes, 12, 17);
        ByteBuffer.wrap(bytes).putInt(29, (int) crc.getValue());
        return bytes;
    }

    /** Altera apenas o SOF, sem criar uma imagem decodificável nas dimensões anunciadas. */
    public static byte[] cabecalhoJpeg(int largura, int altura) throws IOException {
        byte[] bytes = imagem("jpg", 1, 1);
        for (int i = 0; i < bytes.length - 8; i++) {
            if ((bytes[i] & 0xff) == 0xff && (bytes[i + 1] & 0xff) == 0xc0) {
                ByteBuffer.wrap(bytes).putShort(i + 5, (short) altura).putShort(i + 7, (short) largura);
                return bytes;
            }
        }
        throw new IOException("Cabeçalho sintético JPEG não encontrado.");
    }
}
