package com.terraguard.quakexit.b2b.controller;

import com.terraguard.quakexit.b2b.dto.B2bDtos.*;
import com.terraguard.quakexit.b2b.service.B2bDeviceService;
import com.terraguard.quakexit.b2b.service.BuildingUnitService;
import com.terraguard.quakexit.b2b.service.BuildingService;
import com.terraguard.quakexit.subscription.model.SubscriptionEnums.FeatureCode;
import com.terraguard.quakexit.subscription.service.SubscriptionService;
import com.terraguard.quakexit.iam.repository.UserRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequestMapping("/api/v1/b2b") @RequiredArgsConstructor @Tag(name = "B2B")
public class B2bController {
    private final B2bDeviceService service;
    private final BuildingUnitService units;
    private final BuildingService buildings;
    private final UserRepository users;
    private final SubscriptionService subscriptions;
    @GetMapping("/buildings/{id}/dashboard")
    public ResponseEntity<BuildingDashboardDetails> buildingDashboard(
            @PathVariable Long id,
            @RequestParam(required = false) String tower,
            @RequestParam(required = false) String floor,
            Authentication authentication) {
        var user = user(authentication);
        subscriptions.requireFeature(user, FeatureCode.BUILDING_MANAGEMENT);
        return ResponseEntity.ok(buildings.dashboard(id, tower, floor, user));
    }
    @GetMapping("/dashboard/overview")
    public ResponseEntity<?> dashboard(Authentication authentication) {
        var user = user(authentication);
        if (user.getRole() != com.terraguard.quakexit.common.enums.DomainEnums.Role.B2B_SUPERVISOR
            && user.getRole() != com.terraguard.quakexit.common.enums.DomainEnums.Role.B2B_ADMIN
            && user.getRole() != com.terraguard.quakexit.common.enums.DomainEnums.Role.BUILDING_ADMIN
            && user.getRole() != com.terraguard.quakexit.common.enums.DomainEnums.Role.SYSTEM_ADMIN) {
            throw new org.springframework.security.access.AccessDeniedException("Acceso denegado");
        }
        subscriptions.requireFeature(user, FeatureCode.BUILDING_MANAGEMENT);
        return ResponseEntity.ok(buildings.dashboard(user));
    }
    @PostMapping("/devices/bulk-register") public ResponseEntity<BulkRegisterResponse> bulkRegister(@Valid @RequestBody BulkRegisterRequest request, Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.BULK_DEVICE_REGISTRATION); return ResponseEntity.status(HttpStatus.CREATED).body(service.bulkRegister(request, user)); }
    @PostMapping(value = "/devices/bulk-register-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE) public ResponseEntity<BulkRegisterResponse> bulkRegisterCsv(@RequestParam Long buildingId, @RequestPart("file") MultipartFile file, Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.BULK_DEVICE_REGISTRATION); return ResponseEntity.status(HttpStatus.CREATED).body(service.bulkRegisterCsv(buildingId, file, user)); }
    @PostMapping(value = "/devices/batch-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BatchCsvResponse> batchCsv(
            @RequestParam(required = false) Long buildingId,
            @RequestPart("file") MultipartFile file,
            Authentication authentication) {
        var user = user(authentication);
        subscriptions.requireFeature(user, FeatureCode.BULK_DEVICE_REGISTRATION);
        if (buildingId == null) {
            throw new com.terraguard.quakexit.common.exception.ApiExceptions.BusinessRuleException("El parametro buildingId es obligatorio");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.batchRegisterCsv(buildingId, file, user));
    }
    @PostMapping("/alarms/trigger-all") public AlarmResponse triggerAll(@RequestParam Long buildingId, Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.COMMON_AREA_ALARMS); return service.triggerAll(buildingId, user); }
    @GetMapping("/buildings") public java.util.List<BuildingResponse> listBuildings(Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.BUILDING_MANAGEMENT); return buildings.list(user); }
    @PostMapping("/buildings") public ResponseEntity<BuildingResponse> createBuilding(@Valid @RequestBody CreateBuildingRequest request, Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.BUILDING_MANAGEMENT); return ResponseEntity.status(HttpStatus.CREATED).body(buildings.create(request, user)); }
    @GetMapping("/units") public java.util.List<UnitResponse> listUnits(Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.RESIDENT_MANAGEMENT); return units.list(user); }
    @PostMapping("/units") public ResponseEntity<UnitResponse> createUnit(@Valid @RequestBody CreateUnitRequest request, Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.RESIDENT_MANAGEMENT); return ResponseEntity.status(HttpStatus.CREATED).body(units.create(request, user)); }
    private com.terraguard.quakexit.iam.entity.User user(Authentication authentication) { return users.findByEmailIgnoreCase(authentication.getName()).orElseThrow(); }
}
