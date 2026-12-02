package br.edu.utfpr.rufacil.acesso;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.rufacil.cardapio.Refeicao;
import br.edu.utfpr.rufacil.cardapio.RefeicaoRepository;
import br.edu.utfpr.rufacil.carteira.CarteiraService;
import br.edu.utfpr.rufacil.carteira.Movimento;
import br.edu.utfpr.rufacil.comum.Assinador;
import br.edu.utfpr.rufacil.contas.Usuario;
import br.edu.utfpr.rufacil.contas.UsuarioRepository;
import br.edu.utfpr.rufacil.reservas.Reserva;
import br.edu.utfpr.rufacil.reservas.ReservaRepository;

/**
 * Funcionalidade 5 — QR Code e catraca (RN10, RN11).
 * O QR leva usuário + janela de 30 s + nonce, assinado com HMAC. A catraca
 * aceita a janela atual e a anterior (folga para o tempo de leitura) e o nonce
 * só pode ser usado uma vez.
 */
@Service
public class AcessoService {

    public static final int JANELA_SEGUNDOS = 30;

    public record Qr(String token, long expiraEmEpoch) {}
    public record Resultado(boolean liberado, String mensagem, String nome, String perfil, boolean comReserva,
                            long debitoCentavos, String refeicao) {}

    private final Assinador assinador;
    private final UsuarioRepository usuarios;
    private final RefeicaoRepository refeicoes;
    private final ReservaRepository reservas;
    private final PassagemRepository passagens;
    private final CarteiraService carteira;
    private final Clock clock;

    public AcessoService(Assinador assinador, UsuarioRepository usuarios, RefeicaoRepository refeicoes,
                         ReservaRepository reservas, PassagemRepository passagens, CarteiraService carteira, Clock clock) {
        this.assinador = assinador;
        this.usuarios = usuarios;
        this.refeicoes = refeicoes;
        this.reservas = reservas;
        this.passagens = passagens;
        this.carteira = carteira;
        this.clock = clock;
    }

    public Qr gerarQr(Long usuarioId) {
        long janela = Instant.now(clock).getEpochSecond() / JANELA_SEGUNDOS;
        String nonce = UUID.randomUUID().toString().substring(0, 12);
        String token = assinador.assinar("qr|" + usuarioId + "|" + janela + "|" + nonce);
        return new Qr(token, (janela + 1) * JANELA_SEGUNDOS);
    }

    @Transactional
    public Resultado validar(String token) {
        String conteudo = assinador.verificar(token == null ? null : token.trim());
        String[] p = conteudo == null ? new String[0] : conteudo.split("\\|");
        if (p.length != 4 || !p[0].equals("qr")) return negado("QR inválido.");

        long janelaAtual = Instant.now(clock).getEpochSecond() / JANELA_SEGUNDOS;
        long janela = Long.parseLong(p[2]);
        if (janela < janelaAtual - 1 || janela > janelaAtual) return negado("QR expirado. Peça para atualizar.");
        String nonce = p[3];
        if (passagens.existsByNonce(nonce)) return negado("Este QR já foi usado.");

        Usuario u = usuarios.findById(Long.parseLong(p[1])).orElse(null);
        if (u == null) return negado("Usuário não encontrado.");

        Refeicao ref = refeicaoAtual().orElse(null);
        if (ref == null) return negado("Não há refeição sendo servida agora.");
        String nomeRef = ref.getTipo() == Refeicao.Tipo.ALMOCO ? "Almoço" : "Jantar";
        if (passagens.existsByUsuarioIdAndRefeicaoId(u.getId(), ref.getId()))
            return negado("Já passou na catraca neste " + nomeRef.toLowerCase() + ".");

        Instant agora = Instant.now(clock);
        var reserva = reservas.buscarVigente(u.getId(), ref.getId()).filter(r -> r.getStatus() == Reserva.Status.ATIVA);
        long valor;
        boolean comReserva = reserva.isPresent();
        if (comReserva) {
            Reserva r = reserva.get();
            valor = r.getValorCentavos();
            r.consumir();
            u.debitarBloqueado(valor);
        } else {
            valor = u.precoRefeicaoCentavos();
            if (u.getSaldoCentavos() < valor) return negado("Sem reserva e saldo insuficiente.");
            u.debitarSaldo(valor);
        }
        if (valor > 0) carteira.registrar(u, Movimento.Tipo.DEBITO, valor, nomeRef + " " + ref.getData() + (comReserva ? " (reserva)" : ""));
        passagens.save(new Passagem(u, ref, nonce, comReserva, valor, agora));
        return new Resultado(true, "Liberado", u.getNome(), u.getPerfil().name(), comReserva, valor, nomeRef);
    }

    /** Almoço até 15h, jantar depois. */
    java.util.Optional<Refeicao> refeicaoAtual() {
        LocalDate hoje = LocalDate.now(clock);
        Refeicao.Tipo tipo = LocalTime.now(clock).isBefore(LocalTime.of(15, 0)) ? Refeicao.Tipo.ALMOCO : Refeicao.Tipo.JANTAR;
        return refeicoes.findByDataAndTipo(hoje, tipo);
    }

    private static Resultado negado(String msg) {
        return new Resultado(false, msg, null, null, false, 0, null);
    }
}
