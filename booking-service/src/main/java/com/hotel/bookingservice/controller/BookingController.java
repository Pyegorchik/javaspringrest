package com.hotel.bookingservice.controller;

import com.hotel.bookingservice.dto.BookingDto;
import com.hotel.bookingservice.dto.CreateBookingRequest;
import com.hotel.bookingservice.entity.User;
import com.hotel.bookingservice.service.BookingService;
import com.hotel.bookingservice.service.UserService;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;


@RestController
@RequestMapping("/api")
public class BookingController {
    
    private final BookingService bookingService;
    private final UserService userService;
    
    public BookingController(BookingService bookingService, UserService userService) {
        this.bookingService = bookingService;
        this.userService = userService;
    }
    
    @GetMapping("/bookings")
    public ResponseEntity<Page<BookingDto>> getUserBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        
        String username = authentication.getName();
        User user = userService.getUserByUsername(username);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<BookingDto> bookings = bookingService.getUserBookings(user.getId(), pageable);
        return ResponseEntity.ok(bookings);
    }
    
    
    @GetMapping("/booking/{id}")
    public ResponseEntity<BookingDto> getBookingById(
            @PathVariable Long id,
            Authentication authentication) {
        
        String username = authentication.getName();
        User user = userService.getUserByUsername(username);
        
        BookingDto booking = bookingService.getBookingById(id, user.getId());
        return ResponseEntity.ok(booking);
    }
    
    @DeleteMapping("/booking/{id}")
    public ResponseEntity<Void> cancelBooking(
            @PathVariable Long id,
            Authentication authentication) {
        
        String username = authentication.getName();
        User user = userService.getUserByUsername(username);
        
        bookingService.cancelBooking(id, user.getId());
        return ResponseEntity.noContent().build();
    }
}
