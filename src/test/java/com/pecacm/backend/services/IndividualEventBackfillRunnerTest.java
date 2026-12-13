package com.pecacm.backend.services;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.sql.Connection;
import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;

class IndividualEventBackfillRunnerTest {

    @Test
    void backfillsOnlyIndividualEventsAndCanRunMoreThanOnce() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            SingleConnectionDataSource dataSource = new SingleConnectionDataSource(connection, true);
            try {
                JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
                jdbcTemplate.execute("CREATE TABLE events (id INTEGER PRIMARY KEY, event_type TEXT NOT NULL)");
                jdbcTemplate.execute("CREATE TABLE individual_events (id INTEGER PRIMARY KEY)");
                jdbcTemplate.update("INSERT INTO events (id, event_type) VALUES (1, 'INDIVIDUAL'), (2, 'TEAM')");

                IndividualEventBackfillRunner runner = new IndividualEventBackfillRunner(jdbcTemplate);
                DefaultApplicationArguments args = new DefaultApplicationArguments(new String[0]);
                runner.run(args);
                runner.run(args);

                assertThat(jdbcTemplate.queryForList("SELECT id FROM individual_events", Integer.class))
                        .containsExactly(1);
            } finally {
                dataSource.destroy();
            }
        }
    }
}
