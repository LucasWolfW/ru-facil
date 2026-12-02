package br.edu.utfpr.rufacil.reservas;

import java.time.Instant;

import br.edu.utfpr.rufacil.cardapio.Refeicao;
import br.edu.utfpr.rufacil.contas.Usuario;
import jakarta.persistence.*;

@Entity
@Table(name = "reservas")
public class Reserva {

    public enum Status { ATIVA, CANCELADA, CONSUMIDA }
    public enum Opcao { PRINCIPAL, VEGETARIANA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Usuario usuario;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Refeicao refeicao;

    @Enumerated(EnumType.STRING)
    private Opcao opcao;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ATIVA;

    /** Valor bloqueado no momento da reserva (o preço pode mudar depois). */
    private long valorCentavos;

    private Instant criadaEm;

    protected Reserva() {}

    public Reserva(Usuario usuario, Refeicao refeicao, Opcao opcao, long valorCentavos, Instant criadaEm) {
        this.usuario = usuario;
        this.refeicao = refeicao;
        this.opcao = opcao;
        this.valorCentavos = valorCentavos;
        this.criadaEm = criadaEm;
    }

    public void cancelar() { status = Status.CANCELADA; }
    public void consumir() { status = Status.CONSUMIDA; }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Refeicao getRefeicao() { return refeicao; }
    public Opcao getOpcao() { return opcao; }
    public Status getStatus() { return status; }
    public long getValorCentavos() { return valorCentavos; }
}
