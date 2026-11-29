package com.terraguard.quakexit.analytics.service;

import com.terraguard.quakexit.analytics.dto.AnalyticsDtos.ResponseMetrics;
import com.terraguard.quakexit.iam.entity.User;
import com.terraguard.quakexit.simulation.entity.SimulationResult;
import com.terraguard.quakexit.simulation.repository.SimulationResultRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final SimulationResultRepository results;

    public ResponseMetrics responseMetrics(Long buildingId, Long userId, Instant from, Instant to, User requester) {
        if (buildingId == null && userId == null) {
            throw new IllegalArgumentException("Debe indicar buildingId o userId");
        }
        List<Long> samples = new ArrayList<>();
        for (SimulationResult result : results.findAll()) {
            var simulation = result.getSimulation();
            if (simulation == null) continue;
            if (buildingId != null && (simulation.getBuilding() == null
                || !buildingId.equals(simulation.getBuilding().getId()))) continue;
            if (userId != null && (simulation.getTriggeredBy() == null
                || !userId.equals(simulation.getTriggeredBy().getId()))) continue;
            Instant occurredAt = simulation.getStartedAt();
            if (occurredAt == null) occurredAt = simulation.getScheduledAt();
            if (from != null && (occurredAt == null || occurredAt.isBefore(from))) continue;
            if (to != null && (occurredAt == null || occurredAt.isAfter(to))) continue;
            if (result.getLockResponseTimeMs() != null) samples.add(result.getLockResponseTimeMs());
            if (result.getLightResponseTimeMs() != null) samples.add(result.getLightResponseTimeMs());
        }
        if (samples.isEmpty()) return new ResponseMetrics(0L, 0L, 100.0);
        long avg = Math.round(samples.stream().mapToLong(Long::longValue).average().orElse(0));
        List<Long> sorted = samples.stream().sorted(Comparator.naturalOrder()).toList();
        int index = (int) Math.ceil(sorted.size() * 0.95) - 1;
        long p95 = sorted.get(Math.max(0, index));
        long compliant = samples.stream().filter(value -> value <= 5000L).count();
        double compliance = Math.round((compliant * 10000.0 / samples.size())) / 100.0;
        return new ResponseMetrics(avg, p95, compliance);
    }
}
