package com.terraguard.quakexit.subscription.controller;

import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.subscription.dto.SubscriptionDtos.*;
import com.terraguard.quakexit.subscription.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Suscripciones")
public class SubscriptionController {
    private final SubscriptionService service;
    private final UserRepository users;

    @Operation(summary = "Listar planes disponibles", description = "Devuelve los planes de suscripcion, precios y prestaciones disponibles.")
    @GetMapping("/plans")
    public List<PlanResponse> plans() {
        return service.plans();
    }

    @Operation(summary = "Consultar suscripcion actual", description = "Obtiene el plan activo, su vigencia y el estado de la suscripcion del usuario.")
    @GetMapping("/current")
    public CurrentResponse current(Authentication authentication) {
        return service.current(user(authentication));
    }

    @Operation(summary = "Consultar funciones incluidas", description = "Devuelve los codigos de funcionalidades habilitados por el plan actual.")
    @GetMapping("/features")
    public List<String> features(Authentication authentication) {
        return service.features(user(authentication));
    }

    @Operation(summary = "Iniciar compra de suscripcion", description = "Crea el proceso de pago para adquirir o cambiar el plan seleccionado.")
    @PostMapping("/checkout")
    public CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest request, Authentication authentication) {
        return service.checkout(request, user(authentication));
    }

    @Operation(summary = "Simular pago", description = "Ejecuta una simulacion de pago para probar el flujo de compra sin operar con un proveedor real.")
    @PostMapping("/simulate-payment")
    public PaymentResponse simulate(@Valid @RequestBody PaymentRequest request, Authentication authentication) {
        return service.simulatePayment(request, user(authentication));
    }

    @Operation(summary = "Procesar webhook de pago", description = "Recibe y procesa la confirmacion de pago enviada por el proveedor.")
    @PostMapping("/webhook")
    public PaymentResponse webhook(@Valid @RequestBody PaymentRequest request, Authentication authentication) {
        return service.webhook(request, user(authentication));
    }

    @Operation(summary = "Cancelar suscripcion", description = "Cancela la suscripcion activa del usuario.")
    @PostMapping("/cancel")
    public CancelResponse cancel(Authentication authentication) {
        return service.cancel(user(authentication));
    }

    @Operation(summary = "Renovar suscripcion", description = "Renueva la suscripcion actual y genera un nuevo checkout si corresponde.")
    @PostMapping("/renew")
    public CheckoutResponse renew(Authentication authentication) {
        return service.renew(user(authentication));
    }

    private com.terraguard.quakexit.iam.entity.User user(Authentication authentication) {
        return users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
    }
}