package br.edu.utfpr.rufacil.reservas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;

import br.edu.utfpr.rufacil.cardapio.Refeicao;
import br.edu.utfpr.rufacil.cardapio.RefeicaoRepository;
import br.edu.utfpr.rufacil.comum.RegraNegocio;
import br.edu.utfpr.rufacil.comum.Relogio;
import br.edu.utfpr.rufacil.contas.Usuario;
import br.edu.utfpr.rufacil.contas.UsuarioRepository;

/** Regras RN06–RN09 com o relógio fixo em uma quarta-feira às 09:30. */
@SpringBootTest
@ActiveProfiles("test")
class RegrasDeReservaTest {

    static final LocalDate HOJE = LocalDate.of(2026, 11, 25);

    @TestConfiguration
    static class RelogioFixo {
        @Bean @Primary
        Clock relogioDeTeste() {
            return Clock.fixed(LocalDateTime.of(HOJE, java.time.LocalTime.of(9, 30)).atZone(Relogio.FUSO).toInstant(), Relogio.FUSO);
        }
    }

    @Autowired ReservaService service;
    @Autowired UsuarioRepository usuarios;
    @Autowired RefeicaoRepository refeicoes;
    @Autowired ReservaRepository reservas;
    @Autowired br.edu.utfpr.rufacil.carteira.MovimentoRepository movimentos;

    Usuario aluno;

    @BeforeEach
    void preparar() {
        movimentos.deleteAll();
        reservas.deleteAll();
        refeicoes.deleteAll();
        usuarios.deleteAll();
        aluno = new Usuario("Aluno", "aluno@teste.dev", "x", Usuario.Perfil.ESTUDANTE, false);
        aluno.creditar(2600);
        aluno = usuarios.save(aluno);
    }

    Refeicao refeicao(LocalDate data, Refeicao.Tipo tipo, int capacidade) {
        Refeicao r = new Refeicao(data, tipo);
        r.atualizar("Prato", "Veg", null, null, capacidade);
        return refeicoes.save(r);
    }

    @Test
    void reservaBloqueiaOValorDoPerfil() {
        Refeicao almoco = refeicao(HOJE, Refeicao.Tipo.ALMOCO, 10);
        service.reservar(aluno.getId(), almoco.getId(), Reserva.Opcao.PRINCIPAL);
        Usuario u = usuarios.findById(aluno.getId()).orElseThrow();
        assertThat(u.getSaldoCentavos()).isEqualTo(2340);
        assertThat(u.getBloqueadoCentavos()).isEqualTo(260);
    }

    @Test
    void naoReservaDepoisDoHorarioLimite() {
        Refeicao ontem = refeicao(HOJE.minusDays(1), Refeicao.Tipo.JANTAR, 10);
        assertThatThrownBy(() -> service.reservar(aluno.getId(), ontem.getId(), null))
                .isInstanceOf(RegraNegocio.class).hasMessageContaining("encerraram");
    }

    @Test
    void umaReservaPorRefeicao() {
        Refeicao almoco = refeicao(HOJE, Refeicao.Tipo.ALMOCO, 10);
        service.reservar(aluno.getId(), almoco.getId(), null);
        assertThatThrownBy(() -> service.reservar(aluno.getId(), almoco.getId(), null))
                .isInstanceOf(RegraNegocio.class).hasMessageContaining("já tem reserva");
    }

    @Test
    void respeitaACapacidade() {
        Refeicao jantar = refeicao(HOJE, Refeicao.Tipo.JANTAR, 1);
        Usuario outro = new Usuario("Outro", "outro@teste.dev", "x", Usuario.Perfil.ESTUDANTE, false);
        outro.creditar(1000);
        outro = usuarios.save(outro);
        service.reservar(outro.getId(), jantar.getId(), null);
        assertThatThrownBy(() -> service.reservar(aluno.getId(), jantar.getId(), null))
                .isInstanceOf(RegraNegocio.class).hasMessageContaining("vagas");
    }

    @Test
    void cancelarDevolveOValor() {
        Refeicao jantar = refeicao(HOJE, Refeicao.Tipo.JANTAR, 10);
        Reserva r = service.reservar(aluno.getId(), jantar.getId(), null);
        service.cancelar(aluno.getId(), r.getId());
        Usuario u = usuarios.findById(aluno.getId()).orElseThrow();
        assertThat(u.getSaldoCentavos()).isEqualTo(2600);
        assertThat(u.getBloqueadoCentavos()).isZero();
    }

    @Test
    void saldoInsuficienteImpedeReserva() {
        Usuario pobre = usuarios.save(new Usuario("Sem saldo", "pobre@teste.dev", "x", Usuario.Perfil.SERVIDOR, false));
        Refeicao almoco = refeicao(HOJE, Refeicao.Tipo.ALMOCO, 10);
        assertThatThrownBy(() -> service.reservar(pobre.getId(), almoco.getId(), null))
                .isInstanceOf(RegraNegocio.class).hasMessageContaining("Saldo insuficiente");
    }

    @Test
    void tresFaltasNoMesBloqueiamPorSeteDias() {
        for (int d = 1; d <= 3; d++) {
            Refeicao passada = refeicao(HOJE.minusDays(d), Refeicao.Tipo.ALMOCO, 10);
            reservas.save(new Reserva(aluno, passada, Reserva.Opcao.PRINCIPAL, 0, java.time.Instant.now()));
        }
        Refeicao hoje = refeicao(HOJE, Refeicao.Tipo.ALMOCO, 10);
        assertThatThrownBy(() -> service.reservar(aluno.getId(), hoje.getId(), null))
                .isInstanceOf(RegraNegocio.class).hasMessageContaining("faltas");
    }

    @Test
    void bolsistaReservaSemCusto() {
        Usuario bolsista = usuarios.save(new Usuario("Bolsista", "bolsa@teste.dev", "x", Usuario.Perfil.ESTUDANTE, true));
        Refeicao almoco = refeicao(HOJE, Refeicao.Tipo.ALMOCO, 10);
        Reserva r = service.reservar(bolsista.getId(), almoco.getId(), null);
        assertThat(r.getValorCentavos()).isZero();
    }
}
