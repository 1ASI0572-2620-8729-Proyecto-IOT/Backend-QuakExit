package com.terraguard.quakexit.device.controller;

import com.terraguard.quakexit.device.dto.DeviceCommandDtos.EmergencyTestCommandResponse;
import com.terraguard.quakexit.device.dto.DeviceCommandDtos.EmergencyTestCompletionRequest;
import com.terraguard.quakexit.device.service.EmergencyTestService;
import com.terraguard.quakexit.iam.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/internal/devices")
@RequiredArgsConstructor
@Tag(name = "Comandos de dispositivos")
public class DeviceCommandController {
    private final EmergencyTestService service;
    private final UserRepository users;

    @Operation(summary = "Consultar siguiente comando pendiente del dispositivo")
    @GetMapping("/{deviceCode}/commands/next")
    public ResponseEntity<EmergencyTestCommandResponse> next(
            @PathVariable String deviceCode, Authentication authentication) {
        var user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var command = service.poll(deviceCode, user);
            if (command.isEmpty()) return ResponseEntity.noContent().build();
            return ResponseEntity.ok(command.get());
    }

    @Operation(summary = "Confirmar finalización del simulacro de emergencia")
    @PostMapping("/{deviceCode}/commands/{commandId}/complete")
    public ResponseEntity<Void> complete(
            @PathVariable String deviceCode,
            @PathVariable Long commandId,
            @Valid @RequestBody EmergencyTestCompletionRequest request,
            Authentication authentication) {
        var user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        service.complete(deviceCode, commandId, request.succeeded(), user);
        return ResponseEntity.noContent().build();
    }
}
