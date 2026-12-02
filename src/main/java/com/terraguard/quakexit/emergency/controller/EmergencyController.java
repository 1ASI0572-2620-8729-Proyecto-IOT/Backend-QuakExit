package com.terraguard.quakexit.emergency.controller;

import com.terraguard.quakexit.emergency.dto.EmergencyDtos.*;
import com.terraguard.quakexit.emergency.service.SeismicService;
import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.subscription.model.SubscriptionEnums.FeatureCode;
import com.terraguard.quakexit.subscription.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1") @RequiredArgsConstructor @Tag(name = "Emergencias")
public class EmergencyController {
    private final SeismicService service; private final UserRepository users; private final SubscriptionService subscriptions;
    private com.terraguard.quakexit.iam.entity.User user(Authentication a) { return users.findByEmailIgnoreCase(a.getName()).orElseThrow(); }
    @Operation(summary = "Simular lectura MQTT", description = "Procesa internamente una lectura de sensor para probar el flujo de deteccion y activacion de emergencias.")
    @PostMapping("/internal/mqtt/simulate-reading") public ResponseEntity<EventResponse> reading(@Valid @RequestBody ReadingRequest r) { return ResponseEntity.ok(service.process(r)); }
    @Operation(summary = "Marcar emergencia como falsa alarma", description = "Registra que un evento fue una falsa alarma y guarda el motivo indicado por el usuario.")
    @PostMapping("/emergencies/{eventId}/false-alarm") public EventResponse falseAlarm(@PathVariable Long eventId,@Valid @RequestBody FalseAlarmRequest r,Authentication a) { var user = user(a); subscriptions.requireFeature(user, FeatureCode.FALSE_ALARMS); return service.falseAlarm(eventId,r.reason(),user); }
}
