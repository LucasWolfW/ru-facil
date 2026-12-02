package br.edu.utfpr.rufacil.contas;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

import br.edu.utfpr.rufacil.comum.Assinador;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** API sem sessão: cada requisição traz "Authorization: Bearer <token assinado>". */
@Configuration
public class Seguranca {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, Assinador assinador, UsuarioRepository usuarios, Clock clock,
                                @Value("${rufacil.cors}") String cors) throws Exception {
        http.csrf(c -> c.disable())
            .cors(c -> c.configurationSource(cors(cors)))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/auth/**", "/pix/webhook", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/cardapio/**").permitAll()
                .requestMatchers("/admin/**", "/acesso/validar").hasRole("ADMIN")
                .anyRequest().authenticated())
            .addFilterBefore(new FiltroToken(assinador, usuarios, clock), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private CorsConfigurationSource cors(String origens) {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(origens.split(",")));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/**", c);
        return s;
    }

    static class FiltroToken extends OncePerRequestFilter {
        private final Assinador assinador;
        private final UsuarioRepository usuarios;
        private final Clock clock;

        FiltroToken(Assinador assinador, UsuarioRepository usuarios, Clock clock) {
            this.assinador = assinador;
            this.usuarios = usuarios;
            this.clock = clock;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            String h = req.getHeader("Authorization");
            if (h != null && h.startsWith("Bearer ")) {
                String conteudo = assinador.verificar(h.substring(7));
                String[] p = conteudo == null ? new String[0] : conteudo.split("\\|");
                if (p.length == 3 && p[0].equals("sessao") && Long.parseLong(p[2]) > Instant.now(clock).getEpochSecond()) {
                    usuarios.findById(Long.parseLong(p[1])).ifPresent(u -> {
                        var auth = new UsernamePasswordAuthenticationToken(u, null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + (u.getPerfil() == Usuario.Perfil.ADMIN ? "ADMIN" : "USUARIO"))));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
                }
            }
            chain.doFilter(req, res);
        }
    }
}
