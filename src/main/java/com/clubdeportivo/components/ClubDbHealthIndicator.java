package com.clubdeportivo.components;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;


@Component
@RequiredArgsConstructor 
public class ClubDbHealthIndicator implements HealthIndicator {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Health health() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (result != null && result == 1) {
                return Health.up()
                    .withDetail("service", "club-deportivo-api")
                    .withDetail("database", "reachable")
                .build();
            }
            return Health.down()
                .withDetail("service", "club-deportivo-api")
                .withDetail("database", "unexpected result")
            .build();
        } catch (Exception ex) {
            return Health.down(ex)
                .withDetail("service", "club-deportivo-api")
                .withDetail("database", "unreachable")
            .build();
        }
    } 
}