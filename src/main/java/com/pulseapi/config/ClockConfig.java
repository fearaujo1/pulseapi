package com.pulseapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/*
 * Relógio da aplicação. Regras que dependem de "agora" devem recebê-lo
 * por injeção para que possam ser testadas com horário fixo.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
