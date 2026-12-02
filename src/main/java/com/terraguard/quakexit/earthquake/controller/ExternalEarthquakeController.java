package com.terraguard.quakexit.earthquake.controller;

import com.terraguard.quakexit.earthquake.dto.EarthquakeDtos.EarthquakeResponse;
import com.terraguard.quakexit.earthquake.service.EarthquakeIntegrationService;
import com.terraguard.quakexit.iam.repository.UserRepository;
import com.terraguard.quakexit.subscription.model.SubscriptionEnums.FeatureCode;
import com.terraguard.quakexit.subscription.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/external/usgs")
@RequiredArgsConstructor
@Tag(name = "USGS")
public class ExternalEarthquakeController {
    private final EarthquakeIntegrationService service;
    private final UserRepository users;
    private final SubscriptionService subscriptions;

    @Operation(summary = "Consultar sismos recientes de USGS", description = "Obtiene el sismo mas reciente proveniente de USGS, filtrado por magnitud minima y region opcional.")
    @GetMapping("/recent-quakes")
    public EarthquakeResponse recentQuakes(
            @RequestParam(defaultValue = "4.0") double minMagnitude,
            @RequestParam(required = false) String region,
            Authentication authentication) {
        var user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        subscriptions.requireFeature(user, FeatureCode.DASHBOARD);
        return service.latest(minMagnitude, region);
    }
}
