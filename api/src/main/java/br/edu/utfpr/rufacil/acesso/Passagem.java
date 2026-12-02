package br.edu.utfpr.rufacil.acesso;

import java.time.Instant;

import br.edu.utfpr.rufacil.cardapio.Refeicao;
import br.edu.utfpr.rufacil.contas.Usuario;
import jakarta.persistence.*;

/**
 * Registro de passagem na catraca (RN11). O "nonce" do QR é único no banco:
 * é isso que impede reusar o mesmo QR (no desenho final, o Redis faz esse papel).
 */
@Entity
@Table(name = "passagens", uniqueConstraints = {
        @UniqueConstraint(columnNames = "nonce"),
        @UniqueConstraint(columnNames = {"usuario_id", "refeicao_id"})})
public class Passagem {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Usuario usuario;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Refeicao refeicao;

    @Column(nullable = false)
    private String nonce;

    private boolean comReserva;
    private long valorCentavos;
    private Instant registradaEm;

    protected Passagem() {}

    public Passagem(Usuario usuario, Refeicao refeicao, String nonce, boolean comReserva, long valorCentavos, Instant registradaEm) {
        this.usuario = usuario;
        this.refeicao = refeicao;
        this.nonce = nonce;
        this.comReserva = comReserva;
        this.valorCentavos = valorCentavos;
        this.registradaEm = registradaEm;
    }
}
