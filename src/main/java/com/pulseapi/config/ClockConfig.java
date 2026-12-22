package com.pulseapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/*
 * Relógio da aplicação. Regras que dependem de "agora" devem recebê-lo
 * por injeção para que possam ser testadas com horário fixo.
 *
 * O fuso acompanha o fuso padrão da JVM, que é o fuso configurado no
 * sistema (ver FusoHorarioService). Clock.systemDefaultZone() não serve
 * aqui porque fixa o fuso no momento da criação.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return new RelogioFusoSistema();
    }

    static final class RelogioFusoSistema extends Clock {

        @Override
        public ZoneId getZone() {
            return ZoneId.systemDefault();
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.system(zone);
        }

        @Override
        public Instant instant() {
            return Instant.now();
        }

        @Override
        public long millis() {
            return System.currentTimeMillis();
        }
    }
}
