package com.sparklink.recruit.web;

import com.sparklink.recruit.config.AppProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final AppProperties properties;
    private final Instant startedAt = Instant.now();

    public HealthController(JdbcTemplate jdbcTemplate, AppProperties properties) {
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        boolean databaseUp;
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            databaseUp = result != null && result == 1;
        } catch (DataAccessException exception) {
            databaseUp = false;
        }
        Map<String, Object> checks = new LinkedHashMap<>();
        checks.put("database", databaseUp ? "UP" : "DOWN");
        checks.put("ai", StringUtils.hasText(properties.getAi().getApiKey()) ? "LLM_READY" : "FALLBACK_ONLY");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", databaseUp ? "UP" : "DOWN");
        body.put("service", "sparklink");
        body.put("version", properties.getVersion());
        body.put("timestamp", Instant.now().toString());
        body.put("uptimeSeconds", Duration.between(startedAt, Instant.now()).getSeconds());
        body.put("checks", checks);
        return ResponseEntity.status(databaseUp ? 200 : 503).body(body);
    }
}
