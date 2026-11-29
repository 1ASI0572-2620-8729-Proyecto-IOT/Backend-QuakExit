package com.terraguard.quakexit.iam.controller;

import com.terraguard.quakexit.iam.dto.UserDtos.UserSummary;
import com.terraguard.quakexit.device.dto.DeviceDtos.DeviceResponse;
import com.terraguard.quakexit.device.service.DeviceService;
import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.iam.service.UserService;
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
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<UserSummary> list() {
        return service.list();
    }

    @GetMapping("/{email}/devices")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<DeviceResponse> devicesByUserEmail(@PathVariable String email) {
        var user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new com.terraguard.quakexit.common.exception.ApiExceptions.ResourceNotFoundException(
                "Usuario no encontrado"));
        return devices.list(user);
    }
}
