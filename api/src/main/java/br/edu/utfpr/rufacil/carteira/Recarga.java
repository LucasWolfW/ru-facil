package br.edu.utfpr.rufacil.carteira;

import java.time.Instant;

import br.edu.utfpr.rufacil.contas.Usuario;
import jakarta.persistence.*;

/** Cobrança Pix de recarga. O saldo só entra quando o PSP confirma pelo webhook (RN05). */
@Entity
@Table(name = "recargas")
public class Recarga {

    public enum Status { PENDENTE, PAGA, EXPIRADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Usuario usuario;

    private long valorCentavos;

    @Column(nullable = false, unique = true)
    private String txid;

    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDENTE;

    private Instant criadaEm;
    private Instant expiraEm;
    private Instant pagaEm;

    protected Recarga() {}

    public Recarga(Usuario usuario, long valorCentavos, String txid, Instant criadaEm, Instant expiraEm) {
        this.usuario = usuario;
        this.valorCentavos = valorCentavos;
        this.txid = txid;
        this.criadaEm = criadaEm;
        this.expiraEm = expiraEm;
    }

    public void marcarPaga(Instant quando) { status = Status.PAGA; pagaEm = quando; }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public long getValorCentavos() { return valorCentavos; }
    public String getTxid() { return txid; }
    public Status getStatus() { return status; }
    public Instant getExpiraEm() { return expiraEm; }
}
