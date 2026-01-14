package com.hotel.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {
    
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            // Booking Service routes
            .route("booking-service", r -> r
                .path("/api/bookings/**", "/api/user/**", "/api/booking/**")
                .uri("lb://booking-service"))
            
            // Hotel Service routes
            .route("hotel-service", r -> r
                .path("/api/hotels/**", "/api/rooms/**")
                .uri("lb://hotel-service"))
            
            .build();
    }
}