package com.hotel.bookingservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("error", ex.getMessage());
        
        // Определяем статус по типу ошибки
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        
        if (ex.getMessage().contains("not found") || ex.getMessage().contains("Not found")) {
            status = HttpStatus.NOT_FOUND;
        } else if (ex.getMessage().contains("already exists") || 
                   ex.getMessage().contains("Invalid username or password") ||
                   ex.getMessage().contains("Access denied")) {
            status = HttpStatus.BAD_REQUEST;
        } else if (ex.getMessage().contains("unavailable") || 
                   ex.getMessage().contains("already cancelled")) {
            status = HttpStatus.CONFLICT;
        }
        
        return ResponseEntity.status(status).body(error);
    }
}
