package com.fieldops.common;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> health() {
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        String dbStatus = (result != null && result == 1) ? "UP" : "DOWN";
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "database", dbStatus,
                "service", "fieldops-backend"
        ));
    }
}
