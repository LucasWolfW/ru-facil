package br.edu.utfpr.rufacil.carteira;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimentoRepository extends JpaRepository<Movimento, Long> {
    List<Movimento> findTop30ByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);
}
