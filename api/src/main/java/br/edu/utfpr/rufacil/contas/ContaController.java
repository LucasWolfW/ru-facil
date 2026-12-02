package br.edu.utfpr.rufacil.contas;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import br.edu.utfpr.rufacil.comum.Assinador;
import br.edu.utfpr.rufacil.comum.RegraNegocio;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Funcionalidade 1 — Contas (RN01–RN03).
 * No MVP o login é por e-mail e senha; a integração com o SSO da UTFPR fica
 * atrás desta mesma porta (ver README, "Decisões do MVP").
 */
@RestController
public class ContaController {

    public record CadastroReq(@NotBlank String nome, @Email @NotBlank String email,
                              @Size(min = 6) String senha, Usuario.Perfil perfil, Boolean bolsista) {}
    public record LoginReq(@NotBlank String email, @NotBlank String senha) {}
    public record UsuarioRes(Long id, String nome, String email, String perfil, boolean bolsista,
                             long saldoCentavos, long bloqueadoCentavos, long precoRefeicaoCentavos) {
        static UsuarioRes de(Usuario u) {
            return new UsuarioRes(u.getId(), u.getNome(), u.getEmail(), u.getPerfil().name(), u.isBolsista(),
                    u.getSaldoCentavos(), u.getBloqueadoCentavos(), u.precoRefeicaoCentavos());
        }
    }
    public record TokenRes(String token, UsuarioRes usuario) {}

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final Assinador assinador;
    private final Clock clock;

    public ContaController(UsuarioRepository usuarios, PasswordEncoder encoder, Assinador assinador, Clock clock) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.assinador = assinador;
        this.clock = clock;
    }

    @PostMapping("/auth/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public TokenRes cadastrar(@Valid @RequestBody CadastroReq r) {
        if (usuarios.existsByEmailIgnoreCase(r.email())) throw new RegraNegocio("E-mail já cadastrado.");
        Usuario.Perfil perfil = r.perfil() == null || r.perfil() == Usuario.Perfil.ADMIN ? Usuario.Perfil.VISITANTE : r.perfil();
        // Gratuidade só para estudante (RN03).
        boolean bolsista = perfil == Usuario.Perfil.ESTUDANTE && Boolean.TRUE.equals(r.bolsista());
        Usuario u = usuarios.save(new Usuario(r.nome().trim(), r.email().trim().toLowerCase(), encoder.encode(r.senha()), perfil, bolsista));
        return new TokenRes(emitirToken(u), UsuarioRes.de(u));
    }

    @PostMapping("/auth/login")
    public TokenRes login(@Valid @RequestBody LoginReq r) {
        Usuario u = usuarios.findByEmailIgnoreCase(r.email().trim())
                .filter(x -> encoder.matches(r.senha(), x.getSenhaHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos."));
        return new TokenRes(emitirToken(u), UsuarioRes.de(u));
    }

    @GetMapping("/me")
    public UsuarioRes eu(@AuthenticationPrincipal Usuario eu) {
        return UsuarioRes.de(usuarios.findById(eu.getId()).orElseThrow());
    }

    private String emitirToken(Usuario u) {
        long exp = Instant.now(clock).plus(Duration.ofDays(7)).getEpochSecond();
        return assinador.assinar("sessao|" + u.getId() + "|" + exp);
    }
}
