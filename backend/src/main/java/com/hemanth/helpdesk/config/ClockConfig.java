package com.hemanth.helpdesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Services read the time from this Clock instead of calling LocalDateTime.now() directly.
 * Tests can then swap in a fixed clock and check SLA rules without waiting hours.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
