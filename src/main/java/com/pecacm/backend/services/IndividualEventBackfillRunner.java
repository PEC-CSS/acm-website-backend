package com.pecacm.backend.services;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class IndividualEventBackfillRunner implements ApplicationRunner {

    private static final String BACKFILL_INDIVIDUAL_EVENTS = """
            INSERT INTO individual_events (id)
            SELECT id FROM events WHERE event_type = 'INDIVIDUAL'
            ON CONFLICT DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.update(BACKFILL_INDIVIDUAL_EVENTS);
    }
}
