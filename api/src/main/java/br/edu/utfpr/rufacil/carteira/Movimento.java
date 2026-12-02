package br.edu.utfpr.rufacil.carteira;

import java.time.Instant;

import br.edu.utfpr.rufacil.contas.Usuario;
import jakarta.persistence.*;

/** Linha do extrato da carteira. */
@Entity
@Table(name = "movimentos")
public class Movimento {

    public enum Tipo { RECARGA, BLOQUEIO, DESBLOQUEIO, DEBITO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Usuario usuario;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Tipo tipo;

    private long valorCentavos;
    private String descricao;
    private Instant criadoEm;

    protected Movimento() {}

    public Movimento(Usuario usuario, Tipo tipo, long valorCentavos, String descricao, Instant criadoEm) {
        this.usuario = usuario;
        this.tipo = tipo;
        this.valorCentavos = valorCentavos;
        this.descricao = descricao;
        this.criadoEm = criadoEm;
    }

    public Long getId() { return id; }
    public Tipo getTipo() { return tipo; }
    public long getValorCentavos() { return valorCentavos; }
    public String getDescricao() { return descricao; }
    public Instant getCriadoEm() { return criadoEm; }
}
