package br.edu.utfpr.rufacil.comum;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Assinatura HMAC-SHA256 usada no token de sessão e no QR Code dinâmico (RN10).
 * Formato: base64url(conteudo) + "." + base64url(hmac(conteudo)).
 */
@Component
public class Assinador {

    private final byte[] chave;

    public Assinador(@Value("${rufacil.segredo}") String segredo) {
        this.chave = segredo.getBytes(StandardCharsets.UTF_8);
    }

    public String assinar(String conteudo) {
        String corpo = b64(conteudo.getBytes(StandardCharsets.UTF_8));
        return corpo + "." + b64(hmac(corpo));
    }

    /** Devolve o conteúdo se a assinatura confere; senão null. */
    public String verificar(String token) {
        if (token == null) return null;
        int i = token.lastIndexOf('.');
        if (i <= 0) return null;
        String corpo = token.substring(0, i);
        byte[] esperado = hmac(corpo);
        byte[] recebido;
        try {
            recebido = Base64.getUrlDecoder().decode(token.substring(i + 1));
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!MessageDigest.isEqual(esperado, recebido)) return null;
        return new String(Base64.getUrlDecoder().decode(corpo), StandardCharsets.UTF_8);
    }

    private byte[] hmac(String s) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chave, "HmacSHA256"));
            return mac.doFinal(s.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String b64(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
