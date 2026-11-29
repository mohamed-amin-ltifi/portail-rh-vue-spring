package com.portail.employes.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    /** Injected wherever "today" matters, so tests can pin the date. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
