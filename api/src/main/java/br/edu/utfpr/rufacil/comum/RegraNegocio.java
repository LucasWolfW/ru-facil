package br.edu.utfpr.rufacil.comum;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Violação de regra de negócio: vira HTTP 422 com a mensagem para o usuário. */
public class RegraNegocio extends ResponseStatusException {
    public RegraNegocio(String mensagem) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, mensagem);
    }
}
