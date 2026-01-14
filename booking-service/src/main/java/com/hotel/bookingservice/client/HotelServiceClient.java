package com.hotel.bookingservice.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class HotelServiceClient {
    
    private static final Logger log = LoggerFactory.getLogger(HotelServiceClient.class);
    
    private final RestTemplate restTemplate;
    
    @Value("${hotel.service.url:http://localhost:8081}")
    private String hotelServiceUrl;
    
    public HotelServiceClient(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(3))
                .setReadTimeout(Duration.ofSeconds(3))
                .build();
    }
    
    private HttpHeaders getHeaders() {
        HttpHeaders headers = new HttpHeaders();
        String traceId = MDC.get("traceId");
        if (traceId != null) {
            headers.add("X-Trace-Id", traceId);
        }
        return headers;
    }
    
    @CircuitBreaker(name = "hotelService", fallbackMethod = "getRecommendedRoomsFallback")
    public List<Map<String, Object>> getRecommendedRooms() {
        try {
            String url = hotelServiceUrl + "/api/rooms/recommend";
            HttpEntity<?> entity = new HttpEntity<>(getHeaders());
            ResponseEntity<List> response = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
            return response.getBody();
        } catch (Exception e) {
            log.error("Failed to get recommended rooms: {}", e.getMessage());
            throw new RuntimeException("Hotel service unavailable");
        }
    }
    
    private List<Map<String, Object>> getRecommendedRoomsFallback(Exception e) {
        log.warn("Circuit breaker activated for getRecommendedRooms, returning empty list");
        return Collections.emptyList();
    }
    
    @CircuitBreaker(name = "hotelService", fallbackMethod = "confirmAvailabilityFallback")
    @Retryable(
        retryFor = {Exception.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public boolean confirmAvailability(Long roomId, String requestId) {
        try {
            String url = hotelServiceUrl + "/api/rooms/" + roomId + "/confirm-availability";
            HttpEntity<?> entity = new HttpEntity<>(getHeaders());
            restTemplate.exchange(url, HttpMethod.POST, entity, Void.class);
            log.info("Room {} availability confirmed (requestId: {})", roomId, requestId);
            return true;
        } catch (Exception e) {
            log.error("Failed to confirm room {} availability: {}", roomId, e.getMessage());
            throw e;
        }
    }
    
    private boolean confirmAvailabilityFallback(Long roomId, String requestId, Exception e) {
        log.error("Circuit breaker activated for confirmAvailability, room {} unavailable", roomId);
        return false;
    }
    
    public void releaseRoom(Long roomId) {
        try {
            String url = hotelServiceUrl + "/api/rooms/" + roomId + "/release";
            HttpEntity<?> entity = new HttpEntity<>(getHeaders());
            restTemplate.exchange(url, HttpMethod.POST, entity, Void.class);
            log.info("Room {} released (compensation)", roomId);
        } catch (Exception e) {
            log.error("Failed to release room {}: {}", roomId, e.getMessage());
        }
    }
}