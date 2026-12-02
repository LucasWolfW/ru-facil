package br.edu.utfpr.rufacil.contas;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {

    public enum Perfil { ESTUDANTE, SERVIDOR, VISITANTE, ADMIN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String senhaHash;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Perfil perfil;

    /** Bolsista do auxílio estudantil: gratuidade (RN03). */
    private boolean bolsista;

    /** Saldo disponível em centavos (dinheiro nunca em double). */
    private long saldoCentavos;

    /** Valor bloqueado por reservas ativas (RN08). */
    private long bloqueadoCentavos;

    protected Usuario() {}

    public Usuario(String nome, String email, String senhaHash, Perfil perfil, boolean bolsista) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
        this.bolsista = bolsista;
    }

    /** Preço da refeição pelo perfil (RN02–RN03). */
    public long precoRefeicaoCentavos() {
        if (bolsista) return 0;
        return switch (perfil) {
            case ESTUDANTE -> 260;
            case SERVIDOR -> 650;
            case VISITANTE, ADMIN -> 1200;
        };
    }

    public void creditar(long v) { saldoCentavos += v; }

    public void bloquear(long v) {
        if (saldoCentavos < v) throw new br.edu.utfpr.rufacil.comum.RegraNegocio("Saldo insuficiente. Faça uma recarga Pix.");
        saldoCentavos -= v;
        bloqueadoCentavos += v;
    }

    public void desbloquear(long v) { bloqueadoCentavos -= v; saldoCentavos += v; }

    /** Débito do valor que estava bloqueado pela reserva. */
    public void debitarBloqueado(long v) { bloqueadoCentavos -= v; }

    /** Débito direto do saldo (passagem sem reserva, RN11). */
    public void debitarSaldo(long v) {
        if (saldoCentavos < v) throw new br.edu.utfpr.rufacil.comum.RegraNegocio("Saldo insuficiente.");
        saldoCentavos -= v;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public Perfil getPerfil() { return perfil; }
    public boolean isBolsista() { return bolsista; }
    public long getSaldoCentavos() { return saldoCentavos; }
    public long getBloqueadoCentavos() { return bloqueadoCentavos; }
}
