package com.terraguard.quakexit.simulation.service;

import com.terraguard.quakexit.common.enums.DomainEnums.*;
import com.terraguard.quakexit.common.exception.ApiExceptions.BusinessRuleException;
import com.terraguard.quakexit.common.exception.ApiExceptions.InvalidScheduleDateException;
import com.terraguard.quakexit.audit.service.AuditService;
import com.terraguard.quakexit.b2b.repository.BuildingRepository;
import com.terraguard.quakexit.device.entity.Device;
import com.terraguard.quakexit.device.repository.DeviceRepository;
import com.terraguard.quakexit.iam.entity.User;
import com.terraguard.quakexit.simulation.dto.SimulationDtos.*;
import com.terraguard.quakexit.simulation.entity.Simulation;
import com.terraguard.quakexit.simulation.entity.SimulationResult;
import com.terraguard.quakexit.simulation.repository.SimulationRepository;
import com.terraguard.quakexit.simulation.repository.SimulationResultRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class SimulationService {
    private static final int DURATION_SECONDS = 30;
    private final SimulationRepository simulations;
    private final SimulationResultRepository simulationResults;
    private final DeviceRepository devices;
    private final AuditService audit;
    private final BuildingRepository buildings;
    @Transactional
    public ScheduleDrillResponse schedule(ScheduleDrillRequest request, User user) {
        if (request.scheduledAt().isBefore(java.time.Instant.now())) {
            throw new InvalidScheduleDateException("La fecha del simulacro no puede estar en el pasado");
        }
        var building = buildings.findByIdAndOwnerId(request.buildingId(), user.getId())
            .orElseThrow(() -> new com.terraguard.quakexit.common.exception.ApiExceptions.ResourceNotFoundException("Edificio no encontrado"));
        Simulation simulation = Simulation.builder()
            .type(SimulationType.SCHEDULED)
            .status(SimulationStatus.PENDING)
            .building(building)
            .scheduledAt(request.scheduledAt())
            .description(request.description())
            .triggeredBy(user)
            .build();
        simulation = simulations.save(simulation);
        audit.record(user, "DRILL_SCHEDULED", "SIMULATION", simulation.getId(), null, building.getId(),
            java.util.Map.of("scheduledAt", request.scheduledAt().toString()), null);
        return new ScheduleDrillResponse(simulation.getId(), building.getId(),
            simulation.getScheduledAt(), "PENDING", request.description());
    }
    @Transactional(readOnly = true)
    public java.util.List<ScheduleDrillResponse> listScheduled(Long buildingId, User user) {
        var building = buildings.findByIdAndOwnerId(buildingId, user.getId())
            .orElseThrow(() -> new com.terraguard.quakexit.common.exception.ApiExceptions.ResourceNotFoundException("Edificio no encontrado"));
        return simulations.findAll().stream()
            .filter(simulation -> simulation.getBuilding() != null
                && simulation.getBuilding().getId().equals(building.getId()))
            .filter(simulation -> simulation.getType() == SimulationType.SCHEDULED)
            .sorted(java.util.Comparator.comparing(Simulation::getScheduledAt,
                java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
            .map(simulation -> new ScheduleDrillResponse(
                simulation.getId(),
                building.getId(),
                simulation.getScheduledAt(),
                simulation.getStatus() == SimulationStatus.COMPLETED ? "EXECUTED" : simulation.getStatus().name(),
                simulation.getDescription()))
            .toList();
    }
    @Transactional public TriggerResponse trigger(TriggerRequest request, User user) {
        validatePermission(request.target(), user);
        List<Device> targetDevices = targetDevices(request.target(), user);
        Simulation simulation = Simulation.builder().type(request.type() == null ? SimulationType.MANUAL : request.type()).status(SimulationStatus.RUNNING).startedAt(java.time.Instant.now()).triggeredBy(user).build();
        simulations.save(simulation);
        List<DeviceActionResponse> actionResults = new ArrayList<>();
        List<SimulationResult> persistedResults = new ArrayList<>();
        for (Device device : targetDevices) {
            try {
                device.setLightStatus(LightStatus.ON);
                device.setSirenStatus(AlarmStatus.ACTIVE);
                device.setStatus(DeviceStatus.ALERT);
                devices.save(device);
                actionResults.add(new DeviceActionResponse(device.getId(), true, null));
                persistedResults.add(SimulationResult.builder().simulation(simulation).device(device).success(true).build());
            } catch (RuntimeException ex) {
                actionResults.add(new DeviceActionResponse(device.getId(), false, ex.getMessage()));
                persistedResults.add(SimulationResult.builder().simulation(simulation).device(device).success(false).errorMessage(ex.getMessage()).build());
            }
        }
        simulationResults.saveAll(persistedResults);
        long failedActions = actionResults.stream().filter(result -> !result.success()).count();
        audit.record(user, "SIMULATION_STARTED", "SIMULATION", simulation.getId(), null, null, java.util.Map.of("target", request.target().name(), "type", simulation.getType().name(), "devicesAffected", targetDevices.size(), "failedActions", failedActions), null);
        return new TriggerResponse("sim-" + simulation.getId(), true, DURATION_SECONDS, request.target().name(), actionResults);
    }

    private void validatePermission(SimulationTarget target, User user) {
        if (target == SimulationTarget.PRIVATE_HOME && (user.getRole() == Role.BUILDING_ADMIN || user.getRole() == Role.B2B_ADMIN)) {
            throw new BusinessRuleException("Este usuario solo puede activar simulacros de areas comunes");
        }
        if (target == SimulationTarget.COMMON_AREAS && user.getRole() == Role.HOMEOWNER) {
            throw new BusinessRuleException("El usuario no puede activar simulacros de areas comunes");
        }
    }

    private List<Device> targetDevices(SimulationTarget target, User user) {
        return target == SimulationTarget.PRIVATE_HOME ? devices.findByOwnerId(user.getId()) : devices.findByBuildingOwnerId(user.getId());
    }
}
