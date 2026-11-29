package com.terraguard.quakexit.b2b.service;

import com.terraguard.quakexit.b2b.dto.B2bDtos.*;
import com.terraguard.quakexit.b2b.entity.Building;
import com.terraguard.quakexit.b2b.repository.BuildingRepository;
import com.terraguard.quakexit.device.entity.Device;
import com.terraguard.quakexit.device.repository.DeviceRepository;
import com.terraguard.quakexit.common.enums.DomainEnums.DeviceStatus;
import com.terraguard.quakexit.iam.entity.User;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class BuildingService {
    private final BuildingRepository buildings;
    private final DeviceRepository devices;

    @Transactional
    public BuildingResponse create(CreateBuildingRequest request, User owner) {
        Building building = Building.builder()
            .name(request.name())
            .address(request.address())
            .district(request.district())
            .city(request.city())
            .latitude(request.latitude())
            .longitude(request.longitude())
            .totalFloors(request.totalFloors())
            .owner(owner)
            .build();
        return response(buildings.save(building));
    }

    @Transactional(readOnly = true)
    public List<BuildingResponse> list(User owner) {
        return buildings.findByOwnerIdOrderByName(owner.getId()).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public BuildingDashboardResponse dashboard(User owner) {
        var ownedBuildings = buildings.findByOwnerIdOrderByName(owner.getId());
        var allDevices = devices.findByBuildingOwnerId(owner.getId());
        Map<String, DeviceHealthMetrics> towers = new LinkedHashMap<>();
        Map<String, DeviceHealthMetrics> floors = new LinkedHashMap<>();

        for (var building : ownedBuildings) {
            var buildingDevices = allDevices.stream()
                .filter(device -> device.getBuilding() != null && device.getBuilding().getId().equals(building.getId()))
                .toList();
            towers.put(building.getName(), metrics(buildingDevices));
        }

        for (var device : allDevices) {
            String floor = device.getUnit() == null ? "SIN_ASIGNAR" : device.getUnit().getUnitNumber();
            floors.merge(floor, metrics(List.of(device)), BuildingService::mergeMetrics);
        }

        return new BuildingDashboardResponse(
            allDevices.size(),
            count(allDevices, DeviceStatus.ONLINE),
            count(allDevices, DeviceStatus.OFFLINE),
            count(allDevices, DeviceStatus.ALERT),
            floors,
            towers
        );
    }

    @Transactional(readOnly = true)
    public BuildingDashboardDetails dashboard(Long buildingId, String tower, String floor, User owner) {
        Building building = buildings.findByIdAndOwnerId(buildingId, owner.getId())
            .orElseThrow(() -> new com.terraguard.quakexit.common.exception.ApiExceptions.ResourceNotFoundException("Edificio no encontrado"));

        java.util.List<Device> buildingDevices = devices.findByBuildingId(buildingId).stream()
            .filter(device -> tower == null || tower.isBlank()
                || building.getName().equalsIgnoreCase(tower))
            .filter(device -> floor == null || floor.isBlank()
                || (device.getUnit() != null && device.getUnit().getUnitNumber().equalsIgnoreCase(floor)))
            .toList();

        Map<String, DeviceHealthMetrics> towers = new LinkedHashMap<>();
        Map<String, DeviceHealthMetrics> floorsMap = new LinkedHashMap<>();
        towers.put(building.getName(), metrics(buildingDevices));
        for (Device device : buildingDevices) {
            String department = device.getUnit() == null ? "SIN_ASIGNAR" : device.getUnit().getUnitNumber();
            floorsMap.merge(department, metrics(List.of(device)), BuildingService::mergeMetrics);
        }

        int total = buildingDevices.size();
        int online = count(buildingDevices, DeviceStatus.ONLINE);
        int offline = count(buildingDevices, DeviceStatus.OFFLINE);
        int alerts = count(buildingDevices, DeviceStatus.ALERT);
        double onlinePercentage = total == 0 ? 0.0 : (online * 100.0 / total);
        return new BuildingDashboardDetails(floorsMap.size(), total, online, offline, alerts,
            Math.round(onlinePercentage * 100.0) / 100.0, alerts, floorsMap, towers);
    }

    private int count(List<Device> devices, DeviceStatus status) {
        return (int) devices.stream().filter(device -> device.getStatus() == status).count();
    }

    private DeviceHealthMetrics metrics(List<Device> devices) {
        return new DeviceHealthMetrics(devices.size(), count(devices, DeviceStatus.ONLINE),
            count(devices, DeviceStatus.OFFLINE), count(devices, DeviceStatus.ALERT));
    }

    private static DeviceHealthMetrics mergeMetrics(DeviceHealthMetrics left, DeviceHealthMetrics right) {
        return new DeviceHealthMetrics(left.total() + right.total(), left.online() + right.online(),
            left.offline() + right.offline(), left.alert() + right.alert());
    }

    private BuildingResponse response(Building building) {
        return new BuildingResponse(building.getId(), building.getName(), building.getAddress(),
            building.getDistrict(), building.getCity(), building.getLatitude(), building.getLongitude(),
            building.getTotalFloors());
    }
}
