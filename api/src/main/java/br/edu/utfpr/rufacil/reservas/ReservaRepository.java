package br.edu.utfpr.rufacil.reservas;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    /** Vagas ocupadas: reservas ativas ou já consumidas (RN14). */
    @Query("select count(r) from Reserva r where r.refeicao.id = ?1 and r.status <> br.edu.utfpr.rufacil.reservas.Reserva.Status.CANCELADA")
    long contarOcupadas(Long refeicaoId);

    @Query("select r from Reserva r where r.usuario.id = ?1 and r.refeicao.id = ?2 and r.status <> br.edu.utfpr.rufacil.reservas.Reserva.Status.CANCELADA")
    Optional<Reserva> buscarVigente(Long usuarioId, Long refeicaoId);

    @Query("select r from Reserva r join fetch r.refeicao where r.usuario.id = ?1 and r.refeicao.data >= ?2 order by r.refeicao.data, r.refeicao.tipo")
    List<Reserva> doUsuarioAPartirDe(Long usuarioId, LocalDate data);

    /** Faltas (RN09): reserva que continuou ATIVA depois que a refeição passou. */
    @Query("select count(r) from Reserva r where r.usuario.id = ?1 and r.status = br.edu.utfpr.rufacil.reservas.Reserva.Status.ATIVA and r.refeicao.data >= ?2 and r.refeicao.data < ?3")
    long contarFaltas(Long usuarioId, LocalDate desde, LocalDate ate);

    @Query("select max(r.refeicao.data) from Reserva r where r.usuario.id = ?1 and r.status = br.edu.utfpr.rufacil.reservas.Reserva.Status.ATIVA and r.refeicao.data < ?2")
    LocalDate ultimaFalta(Long usuarioId, LocalDate ate);
}
