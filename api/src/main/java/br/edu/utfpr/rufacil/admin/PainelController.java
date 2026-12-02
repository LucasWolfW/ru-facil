package br.edu.utfpr.rufacil.admin;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import br.edu.utfpr.rufacil.acesso.PassagemRepository;
import br.edu.utfpr.rufacil.cardapio.RefeicaoRepository;
import br.edu.utfpr.rufacil.reservas.ReservaRepository;

/** Painel do gestor: previsão (reservas) × realizado (passagens) por refeição (RN15). */
@RestController
@RequestMapping("/admin/painel")
public class PainelController {

    public record Linha(Long refeicaoId, LocalDate data, String tipo, String principal, int capacidade,
                        long previstas, long realizadas) {}

    private final RefeicaoRepository refeicoes;
    private final ReservaRepository reservas;
    private final PassagemRepository passagens;
    private final Clock clock;

    public PainelController(RefeicaoRepository refeicoes, ReservaRepository reservas, PassagemRepository passagens, Clock clock) {
        this.refeicoes = refeicoes;
        this.reservas = reservas;
        this.passagens = passagens;
        this.clock = clock;
    }

    @GetMapping
    public List<Linha> semana(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        LocalDate seg = (data != null ? data : LocalDate.now(clock)).with(DayOfWeek.MONDAY);
        return refeicoes.findByDataBetweenOrderByDataAscTipoAsc(seg, seg.plusDays(6)).stream()
                .map(r -> new Linha(r.getId(), r.getData(), r.getTipo().name(), r.getPrincipal(), r.getCapacidade(),
                        reservas.contarOcupadas(r.getId()), passagens.countByRefeicaoId(r.getId())))
                .toList();
    }
}
