package br.edu.utfpr.rufacil.comum;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Relógio injetável: os testes trocam por um relógio fixo para validar horários-limite. */
@Configuration
public class Relogio {
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @Bean
    Clock clock() {
        return Clock.system(FUSO);
    }
}
