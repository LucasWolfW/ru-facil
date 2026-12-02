package br.edu.utfpr.rufacil.reservas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import br.edu.utfpr.rufacil.contas.Usuario;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/reservas")
public class ReservaController {

    public record ReservaReq(@NotNull Long refeicaoId, Reserva.Opcao opcao) {}
    public record ReservaRes(Long id, Long refeicaoId, LocalDate data, String tipo, String prato, String opcao,
                             String status, long valorCentavos) {
        static ReservaRes de(Reserva r) {
            var ref = r.getRefeicao();
            String prato = r.getOpcao() == Reserva.Opcao.VEGETARIANA ? ref.getVegetariano() : ref.getPrincipal();
            return new ReservaRes(r.getId(), ref.getId(), ref.getData(), ref.getTipo().name(), prato,
                    r.getOpcao().name(), r.getStatus().name(), r.getValorCentavos());
        }
    }

    private final ReservaService service;
    private final ReservaRepository reservas;
    private final Clock clock;

    public ReservaController(ReservaService service, ReservaRepository reservas, Clock clock) {
        this.service = service;
        this.reservas = reservas;
        this.clock = clock;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaRes reservar(@AuthenticationPrincipal Usuario eu, @RequestBody ReservaReq r) {
        return ReservaRes.de(service.reservar(eu.getId(), r.refeicaoId(), r.opcao()));
    }

    @DeleteMapping("/{id}")
    public ReservaRes cancelar(@AuthenticationPrincipal Usuario eu, @PathVariable Long id) {
        return ReservaRes.de(service.cancelar(eu.getId(), id));
    }

    @GetMapping
    public List<ReservaRes> minhas(@AuthenticationPrincipal Usuario eu) {
        return reservas.doUsuarioAPartirDe(eu.getId(), LocalDate.now(clock).minusDays(7)).stream().map(ReservaRes::de).toList();
    }
}
