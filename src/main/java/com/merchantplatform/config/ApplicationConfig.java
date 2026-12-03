package com.merchantplatform.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Application-wide infrastructure beans.
 */
@Configuration
public class ApplicationConfig {

    /**
     * Single UTC clock for all business timestamps (expiry checks, transaction numbers, reports).
     * Injecting it keeps time-dependent logic testable.
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
