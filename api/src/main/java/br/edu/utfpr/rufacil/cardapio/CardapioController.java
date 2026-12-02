package br.edu.utfpr.rufacil.cardapio;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import br.edu.utfpr.rufacil.reservas.ReservaRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Funcionalidade 2 — Cardápio: o usuário consulta a semana; o gestor publica (RN12, RN14). */
@RestController
public class CardapioController {

    public record RefeicaoRes(Long id, LocalDate data, String tipo, String principal, String vegetariano,
                              String acompanhamentos, String alergenicos, int capacidade, long reservadas,
                              String limiteReserva) {}
    public record PublicarReq(@NotNull LocalDate data, @NotNull Refeicao.Tipo tipo, @NotBlank String principal,
                              @NotBlank String vegetariano, String acompanhamentos, String alergenicos,
                              @Min(1) int capacidade) {}

    private final RefeicaoRepository refeicoes;
    private final ReservaRepository reservas;
    private final Clock clock;

    public CardapioController(RefeicaoRepository refeicoes, ReservaRepository reservas, Clock clock) {
        this.refeicoes = refeicoes;
        this.reservas = reservas;
        this.clock = clock;
    }

    /** Semana (segunda a domingo) que contém a data informada; padrão: hoje. */
    @GetMapping("/cardapio")
    public List<RefeicaoRes> semana(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        LocalDate base = data != null ? data : LocalDate.now(clock);
        LocalDate seg = base.with(DayOfWeek.MONDAY);
        return refeicoes.findByDataBetweenOrderByDataAscTipoAsc(seg, seg.plusDays(6)).stream().map(this::res).toList();
    }

    @PostMapping("/admin/cardapio")
    @Transactional
    public RefeicaoRes publicar(@Valid @RequestBody PublicarReq r) {
        Refeicao ref = refeicoes.findByDataAndTipo(r.data(), r.tipo()).orElseGet(() -> new Refeicao(r.data(), r.tipo()));
        ref.atualizar(r.principal(), r.vegetariano(), r.acompanhamentos(), r.alergenicos(), r.capacidade());
        return res(refeicoes.save(ref));
    }

    RefeicaoRes res(Refeicao r) {
        return new RefeicaoRes(r.getId(), r.getData(), r.getTipo().name(), r.getPrincipal(), r.getVegetariano(),
                r.getAcompanhamentos(), r.getAlergenicos(), r.getCapacidade(), reservas.contarOcupadas(r.getId()),
                r.getTipo().limite.toString());
    }
}
