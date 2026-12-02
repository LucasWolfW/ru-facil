package br.edu.utfpr.rufacil.carteira;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RecargaRepository extends JpaRepository<Recarga, Long> {
    Optional<Recarga> findByTxid(String txid);
}
