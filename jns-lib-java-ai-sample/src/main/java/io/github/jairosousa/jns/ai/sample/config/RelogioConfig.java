package io.github.jairosousa.jns.ai.sample.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class RelogioConfig {

    /** Relógio injetável: os testes conseguem "avançar o tempo" para simular expiração. */
    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }
}
