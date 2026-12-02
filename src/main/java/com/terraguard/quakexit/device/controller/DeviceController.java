package com.terraguard.quakexit.device.controller;

import com.terraguard.quakexit.device.dto.DeviceDtos.*;
import com.terraguard.quakexit.device.dto.DeviceCommandDtos.EmergencyTestCommandResponse;
import com.terraguard.quakexit.device.service.DeviceService;
import com.terraguard.quakexit.device.service.EmergencyTestService;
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

@RestController @RequestMapping("/api/v1/devices") @RequiredArgsConstructor @Tag(name = "Dispositivos")
public class DeviceController {
    private final DeviceService service; private final EmergencyTestService emergencyTests; private final UserRepository users; private final SubscriptionService subscriptions;
    private com.terraguard.quakexit.iam.entity.User user(Authentication a) { return users.findByEmailIgnoreCase(a.getName()).orElseThrow(); }
    @Operation(summary = "Vincular dispositivo", description = "Asocia un dispositivo IoT a la cuenta y configuracion del usuario.")
    @PostMapping("/bind") public ResponseEntity<DeviceResponse> bind(@Valid @RequestBody BindRequest r, Authentication a) { var user = user(a); subscriptions.requireFeature(user, FeatureCode.DEVICE_CONTROL_BASIC); return ResponseEntity.status(HttpStatus.CREATED).body(service.bind(r,user)); }
    @Operation(summary = "Listar dispositivos", description = "Devuelve todos los dispositivos vinculados al usuario autenticado.")
    @GetMapping public java.util.List<DeviceResponse> list(Authentication a) { var user = user(a); subscriptions.requireFeature(user, FeatureCode.DEVICE_STATUS); return service.list(user); }
    @Operation(summary = "Consultar estado de un dispositivo", description = "Obtiene el estado actual, conectividad y ultima lectura de un dispositivo.")
    @GetMapping("/{id}/status") public DeviceResponse status(@PathVariable Long id, Authentication a) { var user = user(a); subscriptions.requireFeature(user, FeatureCode.DEVICE_STATUS); return service.status(id,user); }
    @Operation(summary = "Consultar nivel de baterias", description = "Devuelve el estado de bateria de los dispositivos vinculados y detecta niveles bajos.")
    @GetMapping("/battery-status") public java.util.List<BatteryStatusResponse> batteryStatus(Authentication a) { var user = user(a); subscriptions.requireFeature(user, FeatureCode.DEVICE_STATUS); return service.batteryStatus(user); }
    @Operation(summary = "Desbloquear zona privada", description = "Desbloquea temporalmente el acceso privado asociado a un dispositivo.")
    @PostMapping("/{id}/unlock-private") public DeviceResponse unlockPrivate(@PathVariable Long id, Authentication a) { return service.unlockPrivate(id, user(a)); }
    @Operation(summary = "Cambiar modo de energia", description = "Actualiza el modo de alimentacion o control energetico configurado para un dispositivo.")
    @PutMapping("/{id}/power-mode") public DeviceResponse power(@PathVariable Long id,@Valid @RequestBody PowerModeRequest r,Authentication a) { var user = user(a); subscriptions.requireFeature(user, FeatureCode.DEVICE_CONTROL_BASIC); return service.power(id,r,user); }
    @Operation(summary = "Solicitar simulacro de emergencia de cinco segundos", description = "Encola un comando autenticado para activar luces blancas, sirena intermitente y desbloqueo temporal en el dispositivo propio. El comando caduca si el dispositivo no lo recoge en 30 segundos.")
    @PostMapping("/{id}/emergency-test")
    public ResponseEntity<EmergencyTestCommandResponse> emergencyTest(@PathVariable Long id, Authentication authentication) {
        var user = user(authentication);
        subscriptions.requireFeature(user, FeatureCode.DEVICE_CONTROL_BASIC);
        return ResponseEntity.accepted().body(emergencyTests.request(id, user));
    }
}
