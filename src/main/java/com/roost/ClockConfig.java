package com.roost;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** A clock bean, so tests can fix "today" and dates follow Australian time rather than the server's. */
@Configuration
class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Australia/Sydney"));
    }
}
