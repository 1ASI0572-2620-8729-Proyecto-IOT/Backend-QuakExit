package com.terraguard.quakexit.device.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class DeviceCommandDtos {
    private DeviceCommandDtos() {}

    public record EmergencyTestCommandResponse(
        Long commandId,
        String type,
        String status,
        int durationSeconds,
        Instant expiresAt
    ) {}

    public record EmergencyTestCompletionRequest(@NotNull Boolean succeeded) {}
}
