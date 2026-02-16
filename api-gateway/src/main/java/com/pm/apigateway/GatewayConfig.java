package com.pm.apigateway;

import com.pm.apigateway.filter.JwtValidationGatewayFilterFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    private final JwtValidationGatewayFilterFactory jwtValidationFilter;

    @Value("${gateway.routes.auth-service.uri:http://auth-service:4005}")
    private String authServiceUri;

    @Value("${gateway.routes.patient-service.uri:http://patient-service:4000}")
    private String patientServiceUri;

    public GatewayConfig(JwtValidationGatewayFilterFactory jwtValidationFilter) {
        this.jwtValidationFilter = jwtValidationFilter;
    }

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth-service-route", r -> r
                        .path("/auth/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(authServiceUri))
                .route("api-docs-auth-route", r -> r
                        .path("/api-docs/auth/**")
                        .filters(f -> f.rewritePath("/api-docs/auth", "/v3/api-docs"))
                        .uri(authServiceUri))
                .route("patient-service-route", r -> r
                        .path("/api/patients/**")
                        .filters(f -> f.filter(jwtValidationFilter.apply(new Object())))
                        .uri(patientServiceUri))
                .route("api-docs-patient-route", r -> r
                        .path("/api-docs/patients/**")
                        .filters(f -> f.rewritePath("/api-docs/patients", "/v3/api-docs"))
                        .uri(patientServiceUri))
                .build();
    }
}

