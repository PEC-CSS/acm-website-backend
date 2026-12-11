package com.pecacm.backend.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfiguration {

    @Bean
    public Clock istClock() {
        return Clock.system(ZoneId.of("Asia/Kolkata"));
    }
}
