package br.edu.utfpr.rufacil.cardapio;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RefeicaoRepository extends JpaRepository<Refeicao, Long> {
    List<Refeicao> findByDataBetweenOrderByDataAscTipoAsc(LocalDate inicio, LocalDate fim);
    Optional<Refeicao> findByDataAndTipo(LocalDate data, Refeicao.Tipo tipo);
}
