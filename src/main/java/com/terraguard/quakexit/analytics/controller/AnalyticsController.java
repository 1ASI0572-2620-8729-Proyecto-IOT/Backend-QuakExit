package com.terraguard.quakexit.analytics.controller;

import com.terraguard.quakexit.analytics.dto.AnalyticsDtos.ResponseMetrics;
import com.terraguard.quakexit.analytics.service.AnalyticsService;
import com.terraguard.quakexit.iam.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analitica")
public class AnalyticsController {
    private final AnalyticsService service;
    private final UserRepository users;

    @Operation(summary = "Consultar metricas de respuesta", description = "Obtiene indicadores de tiempos y comportamiento de respuesta ante eventos, con filtros por edificio, usuario y periodo.")
    @GetMapping("/response-metrics")
    public ResponseMetrics responseMetrics(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            Authentication authentication) {
        var requester = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        return service.responseMetrics(buildingId, userId, from, to, requester);
    }
}
