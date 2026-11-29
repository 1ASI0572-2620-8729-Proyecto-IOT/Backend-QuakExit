package com.terraguard.quakexit.simulation.dto;

import com.terraguard.quakexit.common.enums.DomainEnums.SimulationType;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public final class SimulationDtos {
    private SimulationDtos() {}
    public enum SimulationTarget { COMMON_AREAS, PRIVATE_HOME }
    public record TriggerRequest(@NotNull SimulationTarget target, SimulationType type) {}
    public record DeviceActionResponse(@JsonProperty("device_id") Long deviceId, boolean success, @JsonProperty("error_message") String errorMessage) {}
    public record TriggerResponse(@JsonProperty("simulation_id") String simulationId, @JsonProperty("simulation_active") boolean simulationActive, @JsonProperty("duration_seconds") int durationSeconds, String target, List<DeviceActionResponse> results) {}
    public record ScheduleDrillRequest(@NotNull Long buildingId, @NotNull java.time.Instant scheduledAt, String description) {
        public ScheduleDrillRequest(Long buildingId, java.time.Instant scheduledAt) {
            this(buildingId, scheduledAt, null);
        }
    }
    public record ScheduleDrillResponse(Long id, Long buildingId, java.time.Instant scheduledAt, String status, String description) {
        public ScheduleDrillResponse(Long id, Long buildingId, java.time.Instant scheduledAt, String status) {
            this(id, buildingId, scheduledAt, status, null);
        }
    }
}
