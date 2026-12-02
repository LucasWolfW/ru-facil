package br.edu.utfpr.rufacil.admin;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.rufacil.cardapio.Refeicao;
import br.edu.utfpr.rufacil.cardapio.RefeicaoRepository;
import br.edu.utfpr.rufacil.contas.Usuario;
import br.edu.utfpr.rufacil.contas.UsuarioRepository;

/**
 * Dados para demonstrar o MVP: um gestor, um estudante e o cardápio desta
 * semana e da próxima (segunda a sexta). Só cria o que ainda não existe.
 */
@Component
@Profile("!test")
public class DadosIniciais implements CommandLineRunner {

    private static final String[][] PRATOS = {
            {"Frango grelhado", "Grão-de-bico ao curry"},
            {"Carne de panela", "Lasanha de berinjela"},
            {"Peixe ao molho", "Strogonoff de cogumelos"},
            {"Feijoada", "Feijoada vegana"},
            {"Frango xadrez", "Quibe de abóbora"},
    };

    private final UsuarioRepository usuarios;
    private final RefeicaoRepository refeicoes;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String senhaAdmin;

    public DadosIniciais(UsuarioRepository usuarios, RefeicaoRepository refeicoes, PasswordEncoder encoder, Clock clock,
                         @Value("${ADMIN_SENHA:admin123}") String senhaAdmin) {
        this.usuarios = usuarios;
        this.refeicoes = refeicoes;
        this.encoder = encoder;
        this.clock = clock;
        this.senhaAdmin = senhaAdmin;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!usuarios.existsByEmailIgnoreCase("admin@rufacil.dev"))
            usuarios.save(new Usuario("Gestão RU", "admin@rufacil.dev", encoder.encode(senhaAdmin), Usuario.Perfil.ADMIN, false));

        LocalDate seg = LocalDate.now(clock).with(DayOfWeek.MONDAY);
        for (int d = 0; d < 14; d++) {
            LocalDate dia = seg.plusDays(d);
            if (dia.getDayOfWeek().getValue() > 5) continue;
            String[] p = PRATOS[dia.getDayOfWeek().getValue() - 1];
            for (Refeicao.Tipo t : Refeicao.Tipo.values()) {
                if (refeicoes.findByDataAndTipo(dia, t).isPresent()) continue;
                Refeicao r = new Refeicao(dia, t);
                r.atualizar(p[0], p[1], "Arroz · Feijão · Salada", t == Refeicao.Tipo.ALMOCO ? "Glúten" : "Lactose",
                        t == Refeicao.Tipo.ALMOCO ? 400 : 200);
                refeicoes.save(r);
            }
        }
    }
}
