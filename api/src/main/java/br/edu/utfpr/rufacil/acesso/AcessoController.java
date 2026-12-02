package br.edu.utfpr.rufacil.acesso;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import br.edu.utfpr.rufacil.contas.Usuario;

@RestController
@RequestMapping("/acesso")
public class AcessoController {

    public record ValidarReq(String token) {}

    private final AcessoService service;

    public AcessoController(AcessoService service) {
        this.service = service;
    }

    /** QR do usuário logado; o app pede um novo a cada 30 s. */
    @GetMapping("/qr")
    public AcessoService.Qr qr(@AuthenticationPrincipal Usuario eu) {
        return service.gerarQr(eu.getId());
    }

    /** Usado pela catraca (perfil operador/admin). */
    @PostMapping("/validar")
    public AcessoService.Resultado validar(@RequestBody ValidarReq r) {
        return service.validar(r.token());
    }
}
