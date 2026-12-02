package com.terraguard.quakexit.device.service;

import com.terraguard.quakexit.audit.service.AuditService;
import com.terraguard.quakexit.common.enums.DomainEnums.DeviceCommandStatus;
import com.terraguard.quakexit.common.exception.ApiExceptions.BusinessRuleException;
import com.terraguard.quakexit.common.exception.ApiExceptions.ResourceNotFoundException;
import com.terraguard.quakexit.device.dto.DeviceCommandDtos.EmergencyTestCommandResponse;
import com.terraguard.quakexit.device.entity.Device;
import com.terraguard.quakexit.device.entity.DeviceCommand;
import com.terraguard.quakexit.device.repository.DeviceCommandRepository;
import com.terraguard.quakexit.device.repository.DeviceRepository;
import com.terraguard.quakexit.iam.entity.User;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmergencyTestService {
    private static final int DURATION_SECONDS = 5;
    private static final Duration COMMAND_TIMEOUT = Duration.ofSeconds(30);
    private static final List<DeviceCommandStatus> ACTIVE_STATUSES =
        List.of(DeviceCommandStatus.PENDING, DeviceCommandStatus.DELIVERED);

    private final DeviceRepository devices;
    private final DeviceCommandRepository commands;
    private final AuditService audit;

    @Transactional
    public EmergencyTestCommandResponse request(Long deviceId, User user) {
        Device device = devices.findByIdForUpdate(deviceId)
            .orElseThrow(() -> new ResourceNotFoundException("Dispositivo no encontrado"));
        requireOwner(device, user);
        expireIfStale(device);

        if (commands.findFirstByDeviceIdAndStatusInOrderByRequestedAtAsc(deviceId, ACTIVE_STATUSES).isPresent()) {
            throw new BusinessRuleException("El dispositivo ya tiene un simulacro pendiente o en curso");
        }

        Instant requestedAt = Instant.now();
        DeviceCommand command = commands.save(DeviceCommand.builder()
            .device(device)
            .status(DeviceCommandStatus.PENDING)
            .durationSeconds(DURATION_SECONDS)
            .requestedAt(requestedAt)
            .build());
        audit.record(user, "EMERGENCY_TEST_REQUESTED", "DEVICE_COMMAND", command.getId(),
            null, device.getBuilding() == null ? null : device.getBuilding().getId(),
            Map.of("deviceId", device.getId(), "durationSeconds", DURATION_SECONDS), null);
        return response(command);
    }

    @Transactional
    public Optional<EmergencyTestCommandResponse> poll(String deviceCode, User user) {
        Device device = devices.findByDeviceCodeForUpdate(deviceCode)
            .orElseThrow(() -> new ResourceNotFoundException("Dispositivo no encontrado"));
        requireOwner(device, user);
        expireIfStale(device);

        var pending = commands.findFirstByDeviceIdAndStatusOrderByRequestedAtAsc(
            device.getId(), DeviceCommandStatus.PENDING);
        if (pending.isEmpty()) return Optional.empty();

        DeviceCommand command = pending.get();
        command.setStatus(DeviceCommandStatus.DELIVERED);
        command.setDeliveredAt(Instant.now());
        device.setLastSeenAt(command.getDeliveredAt());
        return Optional.of(response(commands.save(command)));
    }

    @Transactional
    public void complete(String deviceCode, Long commandId, boolean succeeded, User user) {
        Device device = devices.findByDeviceCodeForUpdate(deviceCode)
            .orElseThrow(() -> new ResourceNotFoundException("Dispositivo no encontrado"));
        requireOwner(device, user);

        DeviceCommand command = commands.findByIdAndDeviceId(commandId, device.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Orden no encontrada"));
        if (command.getStatus() != DeviceCommandStatus.DELIVERED) {
            throw new BusinessRuleException("La orden no está en curso");
        }

        command.setStatus(succeeded ? DeviceCommandStatus.COMPLETED : DeviceCommandStatus.FAILED);
        command.setCompletedAt(Instant.now());
        commands.save(command);
        audit.record(user, succeeded ? "EMERGENCY_TEST_COMPLETED" : "EMERGENCY_TEST_FAILED",
            "DEVICE_COMMAND", command.getId(), null,
            device.getBuilding() == null ? null : device.getBuilding().getId(),
            Map.of("deviceId", device.getId()), null);
    }

    private void expireIfStale(Device device) {
        var active = commands.findFirstByDeviceIdAndStatusInOrderByRequestedAtAsc(
            device.getId(), ACTIVE_STATUSES);
        if (active.isEmpty()) return;

        DeviceCommand command = active.get();
        Instant activityAt = command.getDeliveredAt() == null
            ? command.getRequestedAt() : command.getDeliveredAt();
        if (activityAt.plus(COMMAND_TIMEOUT).isBefore(Instant.now())) {
            command.setStatus(DeviceCommandStatus.EXPIRED);
            command.setCompletedAt(Instant.now());
            commands.save(command);
        }
    }

    private void requireOwner(Device device, User user) {
        if (device.getOwner() == null || !device.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("Dispositivo ajeno");
        }
    }

    private EmergencyTestCommandResponse response(DeviceCommand command) {
        Instant expiresAt = (command.getDeliveredAt() == null
            ? command.getRequestedAt() : command.getDeliveredAt()).plus(COMMAND_TIMEOUT);
        return new EmergencyTestCommandResponse(command.getId(), "EMERGENCY_TEST",
            command.getStatus().name(), command.getDurationSeconds(),
            expiresAt);
    }
}
