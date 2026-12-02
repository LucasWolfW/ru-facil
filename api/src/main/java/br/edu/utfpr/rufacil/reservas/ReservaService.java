package br.edu.utfpr.rufacil.reservas;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.rufacil.cardapio.Refeicao;
import br.edu.utfpr.rufacil.cardapio.RefeicaoRepository;
import br.edu.utfpr.rufacil.carteira.CarteiraService;
import br.edu.utfpr.rufacil.carteira.Movimento;
import br.edu.utfpr.rufacil.comum.RegraNegocio;
import br.edu.utfpr.rufacil.contas.Usuario;
import br.edu.utfpr.rufacil.contas.UsuarioRepository;

/**
 * Funcionalidade 4 — Reservas (RN06–RN09, RN14).
 * Mesmo fluxo do diagrama de sequência da Semana 3: valida horário-limite,
 * duplicidade, capacidade e penalidade; bloqueia o valor e grava a reserva na
 * mesma transação.
 */
@Service
public class ReservaService {

    static final int FALTAS_PARA_PENALIDADE = 3;
    static final int DIAS_DE_PENALIDADE = 7;

    private final ReservaRepository reservas;
    private final RefeicaoRepository refeicoes;
    private final UsuarioRepository usuarios;
    private final CarteiraService carteira;
    private final Clock clock;

    public ReservaService(ReservaRepository reservas, RefeicaoRepository refeicoes, UsuarioRepository usuarios,
                          CarteiraService carteira, Clock clock) {
        this.reservas = reservas;
        this.refeicoes = refeicoes;
        this.usuarios = usuarios;
        this.carteira = carteira;
        this.clock = clock;
    }

    @Transactional
    public Reserva reservar(Long usuarioId, Long refeicaoId, Reserva.Opcao opcao) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow();
        Refeicao ref = refeicoes.findById(refeicaoId).orElseThrow(() -> new RegraNegocio("Refeição não encontrada."));
        LocalDateTime agora = LocalDateTime.now(clock);

        if (agora.isAfter(ref.limiteReserva()))
            throw new RegraNegocio("Reservas para esta refeição encerraram às " + ref.getTipo().limite + ".");
        if (reservas.buscarVigente(u.getId(), ref.getId()).isPresent())
            throw new RegraNegocio("Você já tem reserva para esta refeição.");
        if (reservas.contarOcupadas(ref.getId()) >= ref.getCapacidade())
            throw new RegraNegocio("Não há mais vagas para esta refeição.");
        verificarPenalidade(u.getId(), agora.toLocalDate());

        long valor = u.precoRefeicaoCentavos();
        u.bloquear(valor);
        Reserva r = reservas.save(new Reserva(u, ref, opcao == null ? Reserva.Opcao.PRINCIPAL : opcao, valor, Instant.now(clock)));
        if (valor > 0) carteira.registrar(u, Movimento.Tipo.BLOQUEIO, valor, "Reserva " + descrever(ref));
        return r;
    }

    @Transactional
    public Reserva cancelar(Long usuarioId, Long reservaId) {
        Reserva r = reservas.findById(reservaId).filter(x -> x.getUsuario().getId().equals(usuarioId))
                .orElseThrow(() -> new RegraNegocio("Reserva não encontrada."));
        if (r.getStatus() != Reserva.Status.ATIVA) throw new RegraNegocio("Esta reserva não pode mais ser cancelada.");
        if (LocalDateTime.now(clock).isAfter(r.getRefeicao().limiteReserva()))
            throw new RegraNegocio("O cancelamento sem custo vai até as " + r.getRefeicao().getTipo().limite + ".");
        r.cancelar();
        r.getUsuario().desbloquear(r.getValorCentavos());
        if (r.getValorCentavos() > 0)
            carteira.registrar(r.getUsuario(), Movimento.Tipo.DESBLOQUEIO, r.getValorCentavos(), "Cancelamento " + descrever(r.getRefeicao()));
        return r;
    }

    /** RN09: 3 faltas no mês geram 7 dias sem reservar, contados a partir da última falta. */
    void verificarPenalidade(Long usuarioId, LocalDate hoje) {
        long faltas = reservas.contarFaltas(usuarioId, hoje.withDayOfMonth(1), hoje);
        if (faltas < FALTAS_PARA_PENALIDADE) return;
        LocalDate ultima = reservas.ultimaFalta(usuarioId, hoje);
        if (ultima != null && hoje.isBefore(ultima.plusDays(DIAS_DE_PENALIDADE + 1)))
            throw new RegraNegocio("Você teve " + faltas + " faltas este mês e está sem reservar até " + ultima.plusDays(DIAS_DE_PENALIDADE) + ".");
    }

    static String descrever(Refeicao r) {
        return (r.getTipo() == Refeicao.Tipo.ALMOCO ? "almoço " : "jantar ") + r.getData();
    }
}
