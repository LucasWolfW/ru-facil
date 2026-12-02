package br.edu.utfpr.rufacil.carteira;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.rufacil.comum.RegraNegocio;
import br.edu.utfpr.rufacil.contas.Usuario;
import br.edu.utfpr.rufacil.contas.UsuarioRepository;

/**
 * Funcionalidade 3 — Carteira (RN04, RN05, RN08).
 * Toda mudança de saldo passa por aqui e gera uma linha no extrato, na mesma transação.
 * No MVP não há PSP real: a cobrança é criada aqui e a confirmação chega pelo
 * webhook (ou pelo botão de simulação do app).
 */
@Service
public class CarteiraService {

    private final UsuarioRepository usuarios;
    private final MovimentoRepository movimentos;
    private final RecargaRepository recargas;
    private final Clock clock;

    public CarteiraService(UsuarioRepository usuarios, MovimentoRepository movimentos,
                           RecargaRepository recargas, Clock clock) {
        this.usuarios = usuarios;
        this.movimentos = movimentos;
        this.recargas = recargas;
        this.clock = clock;
    }

    @Transactional
    public Recarga criarRecarga(Long usuarioId, long valorCentavos) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow();
        long minimo = Math.max(u.precoRefeicaoCentavos(), 100);
        if (valorCentavos < minimo) throw new RegraNegocio("Valor mínimo da recarga: R$ " + String.format("%.2f", minimo / 100.0));
        if (valorCentavos > 50_000) throw new RegraNegocio("Valor máximo por recarga: R$ 500,00.");
        Instant agora = Instant.now(clock);
        return recargas.save(new Recarga(u, valorCentavos, UUID.randomUUID().toString().replace("-", ""), agora, agora.plus(Duration.ofMinutes(15))));
    }

    /** Chamado pelo webhook do PSP. Idempotente: confirmar duas vezes não credita duas vezes. */
    @Transactional
    public Recarga confirmarPagamento(String txid) {
        Recarga r = recargas.findByTxid(txid).orElseThrow(() -> new RegraNegocio("Cobrança não encontrada."));
        if (r.getStatus() == Recarga.Status.PAGA) return r;
        Instant agora = Instant.now(clock);
        if (agora.isAfter(r.getExpiraEm())) throw new RegraNegocio("Cobrança expirada.");
        r.marcarPaga(agora);
        Usuario u = r.getUsuario();
        u.creditar(r.getValorCentavos());
        movimentos.save(new Movimento(u, Movimento.Tipo.RECARGA, r.getValorCentavos(), "Recarga Pix", agora));
        return r;
    }

    public void registrar(Usuario u, Movimento.Tipo tipo, long valor, String descricao) {
        movimentos.save(new Movimento(u, tipo, valor, descricao, Instant.now(clock)));
    }
}
