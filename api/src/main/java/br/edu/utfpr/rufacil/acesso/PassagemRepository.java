package br.edu.utfpr.rufacil.acesso;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PassagemRepository extends JpaRepository<Passagem, Long> {
    boolean existsByNonce(String nonce);
    boolean existsByUsuarioIdAndRefeicaoId(Long usuarioId, Long refeicaoId);
    long countByRefeicaoId(Long refeicaoId);
}
