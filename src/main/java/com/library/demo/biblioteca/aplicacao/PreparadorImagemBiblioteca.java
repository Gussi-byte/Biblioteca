package com.library.demo.biblioteca.aplicacao;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Set;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;
import com.library.demo.compartilhado.imagem.LeitorImagem;
import com.library.demo.compartilhado.imagem.PoliticaLeituraImagem;

/** Recebe a prévia JPEG/PNG limitada e a decodifica/reencodifica sem metadados. */
@Component
public class PreparadorImagemBiblioteca {
    private static final int MAX_BYTES = 524288;
    private static final PoliticaLeituraImagem POLITICA =
            new PoliticaLeituraImagem(Set.of("jpeg", "jpg", "png"), 1600, 1600000L);

    public byte[] preparar(String base64) {
        if (base64 == null || base64.isBlank()) return new byte[0];
        if (base64.length() > 699052) throw new IllegalArgumentException("A imagem preparada excede 512 KiB.");
        BufferedImage origem = null;
        BufferedImage imagem = null;
        try {
            byte[] entrada = Base64.getDecoder().decode(base64);
            if (entrada.length == 0 || entrada.length > MAX_BYTES)
                throw new IllegalArgumentException("A imagem preparada excede 512 KiB.");
            origem = LeitorImagem.decodificar(new ByteArrayInputStream(entrada), POLITICA);
            double escala = Math.min(1d, Math.min(1200d / origem.getWidth(), 800d / origem.getHeight()));
            imagem = new BufferedImage(Math.max(1, (int) Math.round(origem.getWidth() * escala)),
                    Math.max(1, (int) Math.round(origem.getHeight() * escala)), BufferedImage.TYPE_INT_RGB);
            Graphics2D desenho = imagem.createGraphics();
            try {
                desenho.setColor(Color.WHITE);
                desenho.fillRect(0, 0, imagem.getWidth(), imagem.getHeight());
                desenho.drawImage(origem, 0, 0, imagem.getWidth(), imagem.getHeight(), null);
            } finally { desenho.dispose(); }
            var saida = new ByteArrayOutputStream();
            if (!ImageIO.write(imagem, "jpeg", saida) || saida.size() > MAX_BYTES)
                throw new IllegalArgumentException("Escolha uma imagem menor para a apresentação.");
            return saida.toByteArray();
        } catch (IOException | LeitorImagem.ImagemInvalidaException erro) {
            throw new IllegalArgumentException("A imagem deve ser JPEG ou PNG válido, com até 1600 pixels por lado.");
        } finally {
            if (origem != null) origem.flush();
            if (imagem != null) imagem.flush();
        }
    }
}
