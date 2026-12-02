package com.terraguard.quakexit.maintenance.controller;

import com.terraguard.quakexit.iam.entity.User;
import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.maintenance.dto.MaintenanceDtos.*;
import com.terraguard.quakexit.maintenance.service.MaintenanceService;
import com.terraguard.quakexit.subscription.model.SubscriptionEnums.FeatureCode;
import com.terraguard.quakexit.subscription.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/maintenance-alerts") @RequiredArgsConstructor @Tag(name = "Mantenimiento")
public class MaintenanceController {
    private final MaintenanceService service; private final UserRepository users; private final SubscriptionService subscriptions;
    private User user(Authentication a) { return users.findByEmailIgnoreCase(a.getName()).orElseThrow(); }
    @Operation(summary = "Listar alertas de mantenimiento", description = "Devuelve las alertas, filtradas por estado, tipo, dispositivo o edificio.")
    @GetMapping public Page<MaintenanceResponse> list(@RequestParam(required = false) String status, @RequestParam(required = false) String type, @RequestParam(required = false) Long deviceId, @RequestParam(required = false) Long buildingId, @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable, Authentication authentication) { subscriptions.requireFeature(user(authentication), FeatureCode.MAINTENANCE); return service.list(status, type, deviceId, buildingId, pageable); }
    @Operation(summary = "Aceptar una alerta de mantenimiento", description = "Marca una alerta como reconocida por el usuario responsable.")
    @PatchMapping("/{id}/acknowledge") public MaintenanceResponse acknowledge(@PathVariable Long id, Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.MAINTENANCE); return service.acknowledge(id, user); }
    @Operation(summary = "Resolver una alerta de mantenimiento", description = "Marca una alerta como resuelta y registra opcionalmente la solucion aplicada.")
    @PatchMapping("/{id}/resolve") public MaintenanceResponse resolve(@PathVariable Long id, @Valid @RequestBody(required = false) ResolutionRequest request, Authentication authentication) { var user = user(authentication); subscriptions.requireFeature(user, FeatureCode.MAINTENANCE); return service.resolve(id, request, user); }
}
