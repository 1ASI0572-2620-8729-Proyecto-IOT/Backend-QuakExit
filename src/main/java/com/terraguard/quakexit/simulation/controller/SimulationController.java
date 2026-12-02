package com.terraguard.quakexit.simulation.controller;

import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.simulation.dto.SimulationDtos.*;
import com.terraguard.quakexit.simulation.service.SimulationService;
import com.terraguard.quakexit.subscription.model.SubscriptionEnums.FeatureCode;
import com.terraguard.quakexit.subscription.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/simulations") @RequiredArgsConstructor @Tag(name = "Simulacros")
public class SimulationController {
    private final SimulationService service;
    private final UserRepository users;
    private final SubscriptionService subscriptions;
    @Operation(summary = "Activar simulacro inmediato", description = "Inicia manualmente un simulacro para un hogar o areas comunes segun el objetivo indicado.")
    @PostMapping("/trigger") public TriggerResponse trigger(@Valid @RequestBody TriggerRequest request, Authentication authentication) { var user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow(); subscriptions.requireFeature(user, request.target() == SimulationTarget.COMMON_AREAS ? FeatureCode.COMMON_AREA_SIMULATIONS : FeatureCode.MANUAL_SIMULATIONS); return service.trigger(request, user); }
    @Operation(summary = "Programar simulacro", description = "Crea un simulacro futuro con fecha, hora y edificio objetivo.")
    @PostMapping("/schedule")
    public org.springframework.http.ResponseEntity<ScheduleDrillResponse> schedule(
            @Valid @RequestBody ScheduleDrillRequest request, Authentication authentication) {
        var user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        subscriptions.requireFeature(user, FeatureCode.COMMON_AREA_SIMULATIONS);
        return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.CREATED)
            .body(service.schedule(request, user));
    }
    @Operation(summary = "Listar simulacros programados", description = "Devuelve los simulacros pendientes o programados para un edificio.")
    @GetMapping("/schedule")
    public java.util.List<ScheduleDrillResponse> listScheduled(
            @RequestParam Long buildingId,
            Authentication authentication) {
        var user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        subscriptions.requireFeature(user, FeatureCode.COMMON_AREA_SIMULATIONS);
        return service.listScheduled(buildingId, user);
    }
}
