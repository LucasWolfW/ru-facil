package br.edu.utfpr.rufacil.carteira;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import br.edu.utfpr.rufacil.contas.Usuario;
import jakarta.validation.constraints.NotBlank;

@RestController
public class CarteiraController {

    public record RecargaReq(long valorCentavos) {}
    public record RecargaRes(Long id, long valorCentavos, String txid, String status, Instant expiraEm, String copiaECola) {
        static RecargaRes de(Recarga r) {
            // "Copia e cola" ilustrativo: o adaptador real do PSP devolveria o BR Code oficial.
            String cc = "00020126RUFACIL" + r.getTxid() + "5204000053039865405" + String.format("%.2f", r.getValorCentavos() / 100.0);
            return new RecargaRes(r.getId(), r.getValorCentavos(), r.getTxid(), r.getStatus().name(), r.getExpiraEm(), cc);
        }
    }
    public record MovimentoRes(String tipo, long valorCentavos, String descricao, Instant criadoEm) {}
    public record WebhookReq(@NotBlank String txid) {}

    private final CarteiraService carteira;
    private final MovimentoRepository movimentos;
    private final RecargaRepository recargas;
    private final String segredoWebhook;

    public CarteiraController(CarteiraService carteira, MovimentoRepository movimentos, RecargaRepository recargas,
                              @Value("${rufacil.pix.webhook-segredo}") String segredoWebhook) {
        this.carteira = carteira;
        this.movimentos = movimentos;
        this.recargas = recargas;
        this.segredoWebhook = segredoWebhook;
    }

    @PostMapping("/carteira/recargas")
    @ResponseStatus(HttpStatus.CREATED)
    public RecargaRes recarregar(@AuthenticationPrincipal Usuario eu, @RequestBody RecargaReq r) {
        return RecargaRes.de(carteira.criarRecarga(eu.getId(), r.valorCentavos()));
    }

    @GetMapping("/carteira/recargas/{id}")
    public RecargaRes status(@AuthenticationPrincipal Usuario eu, @PathVariable Long id) {
        Recarga r = recargas.findById(id).filter(x -> x.getUsuario().getId().equals(eu.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return RecargaRes.de(r);
    }

    @GetMapping("/carteira/extrato")
    public List<MovimentoRes> extrato(@AuthenticationPrincipal Usuario eu) {
        return movimentos.findTop30ByUsuarioIdOrderByCriadoEmDesc(eu.getId()).stream()
                .map(m -> new MovimentoRes(m.getTipo().name(), m.getValorCentavos(), m.getDescricao(), m.getCriadoEm())).toList();
    }

    /** Webhook do PSP Pix (público, autenticado pelo segredo compartilhado no cabeçalho). */
    @PostMapping("/pix/webhook")
    public RecargaRes webhook(@RequestHeader("X-Webhook-Secret") String segredo, @RequestBody WebhookReq r) {
        if (!segredoWebhook.equals(segredo)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return RecargaRes.de(carteira.confirmarPagamento(r.txid()));
    }

    /** Só para demonstração: simula o PSP chamando o webhook (não existe o PSP real no MVP). */
    @PostMapping("/carteira/recargas/{id}/simular-pagamento")
    public RecargaRes simular(@AuthenticationPrincipal Usuario eu, @PathVariable Long id) {
        Recarga r = recargas.findById(id).filter(x -> x.getUsuario().getId().equals(eu.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return RecargaRes.de(carteira.confirmarPagamento(r.getTxid()));
    }
}
