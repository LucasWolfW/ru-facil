package br.edu.utfpr.rufacil.cardapio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.*;

/** Uma refeição do cardápio (almoço ou jantar de um dia), com capacidade (RN12, RN14). */
@Entity
@Table(name = "refeicoes", uniqueConstraints = @UniqueConstraint(columnNames = {"data", "tipo"}))
public class Refeicao {

    public enum Tipo {
        ALMOCO(LocalTime.of(10, 0)), JANTAR(LocalTime.of(16, 0));
        /** Horário-limite para reservar e cancelar (RN06). */
        public final LocalTime limite;
        Tipo(LocalTime limite) { this.limite = limite; }
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate data;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Tipo tipo;

    @Column(nullable = false)
    private String principal;

    @Column(nullable = false)
    private String vegetariano;

    private String acompanhamentos;
    private String alergenicos;

    private int capacidade;

    protected Refeicao() {}

    public Refeicao(LocalDate data, Tipo tipo) {
        this.data = data;
        this.tipo = tipo;
    }

    public LocalDateTime limiteReserva() {
        return data.atTime(tipo.limite);
    }

    public void atualizar(String principal, String vegetariano, String acompanhamentos, String alergenicos, int capacidade) {
        this.principal = principal;
        this.vegetariano = vegetariano;
        this.acompanhamentos = acompanhamentos;
        this.alergenicos = alergenicos;
        this.capacidade = capacidade;
    }

    public Long getId() { return id; }
    public LocalDate getData() { return data; }
    public Tipo getTipo() { return tipo; }
    public String getPrincipal() { return principal; }
    public String getVegetariano() { return vegetariano; }
    public String getAcompanhamentos() { return acompanhamentos; }
    public String getAlergenicos() { return alergenicos; }
    public int getCapacidade() { return capacidade; }
}
