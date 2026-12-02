package com.terraguard.quakexit.iam.controller;

import com.terraguard.quakexit.iam.dto.AuthDtos.*;
import com.terraguard.quakexit.iam.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/auth") @RequiredArgsConstructor @Tag(name="Autenticacion") @SecurityRequirements
public class AuthController {
    private final AuthService authService;
    @Operation(summary = "Registrar una cuenta", description = "Crea un usuario nuevo y devuelve el token de autenticacion junto con sus datos.")
    @PostMapping("/register") public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request)); }
    @Operation(summary = "Iniciar sesion", description = "Valida las credenciales del usuario y devuelve un token JWT para acceder a los recursos protegidos.")
    @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest request) { return authService.login(request); }
}
