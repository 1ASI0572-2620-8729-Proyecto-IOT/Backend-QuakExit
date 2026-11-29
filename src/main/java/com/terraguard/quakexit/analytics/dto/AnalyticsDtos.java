package com.terraguard.quakexit.analytics.dto;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}
    public record ResponseMetrics(Long avgResponseMs, Long p95ResponseMs, double complianceRateUnder5s) {}
}
