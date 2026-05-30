package com.example.library.controller;

import com.example.library.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class HealthController {
    private final DataSource dataSource;

    @GetMapping("/health")
    public Result<Map<String, String>> health() {
        return Result.ok(Map.of("status", "UP"));
    }

    @GetMapping("/ready")
    public Result<Map<String, String>> ready() throws Exception {
        try (Connection ignored = dataSource.getConnection()) {
            return Result.ok(Map.of("status", "UP", "database", "UP"));
        }
    }
}

