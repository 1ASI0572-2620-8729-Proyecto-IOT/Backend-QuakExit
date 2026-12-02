package com.terraguard.quakexit.iam.controller;

import com.terraguard.quakexit.iam.dto.UserDtos.UserSummary;
import com.terraguard.quakexit.device.dto.DeviceDtos.DeviceResponse;
import com.terraguard.quakexit.device.service.DeviceService;
import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.iam.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Usuarios")
public class UserController {
    private final UserService service;
    private final UserRepository users;
    private final DeviceService devices;

    @GetMapping
    @Operation(summary = "Listar usuarios", description = "Devuelve todos los usuarios registrados. Disponible para administradores del sistema.")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<UserSummary> list() {
        return service.list();
    }

    @GetMapping("/{email}/devices")
    @Operation(summary = "Consultar dispositivos de un usuario", description = "Devuelve los dispositivos asociados a la cuenta identificada por su correo electronico.")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<DeviceResponse> devicesByUserEmail(@PathVariable String email) {
        var user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new com.terraguard.quakexit.common.exception.ApiExceptions.ResourceNotFoundException(
                "Usuario no encontrado"));
        return devices.list(user);
    }
}
