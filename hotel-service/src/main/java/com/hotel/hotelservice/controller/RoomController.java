package com.hotel.hotelservice.controller;

import com.hotel.hotelservice.dto.RoomDto;
import com.hotel.hotelservice.dto.RoomRecommendationDto;
import com.hotel.hotelservice.service.RoomService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {
    
    private final RoomService roomService;
    
    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoomDto> createRoom(@RequestBody Map<String, Object> request) {
        Long hotelId = Long.valueOf(request.get("hotelId").toString());
        String roomNumber = request.get("number").toString();
        
        RoomDto created = roomService.createRoom(hotelId, roomNumber);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
    
    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<RoomDto>> getAllAvailableRooms() {
        List<RoomDto> rooms = roomService.getAllAvailableRooms();
        return ResponseEntity.ok(rooms);
    }
    
    @GetMapping("/recommend")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<RoomRecommendationDto>> getRecommendedRooms() {
        List<RoomRecommendationDto> rooms = roomService.getRecommendedRooms();
        return ResponseEntity.ok(rooms);
    }
    
    @PostMapping("/{id}/confirm-availability")
    public ResponseEntity<Void> confirmAvailability(@PathVariable Long id) {
        roomService.confirmAvailability(id);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/{id}/release")
    public ResponseEntity<Void> releaseRoom(@PathVariable Long id) {
        roomService.releaseRoom(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<RoomDto>> getAllAvailableRooms(
            @RequestParam(required = false) Long hotelId) {
        List<RoomDto> rooms = roomService.getAllAvailableRooms(hotelId);
        return ResponseEntity.ok(rooms);
    }
}
