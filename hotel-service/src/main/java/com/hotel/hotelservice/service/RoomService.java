package com.hotel.hotelservice.service;

import com.hotel.hotelservice.dto.RoomDto;
import com.hotel.hotelservice.dto.RoomRecommendationDto;
import com.hotel.hotelservice.entity.Hotel;
import com.hotel.hotelservice.entity.Room;
import com.hotel.hotelservice.repository.HotelRepository;
import com.hotel.hotelservice.repository.RoomRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoomService {
    
    private static final Logger log = LoggerFactory.getLogger(RoomService.class);
    
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    
    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository) {
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
    }
    
    @Transactional
    public RoomDto createRoom(Long hotelId, String roomNumber) {
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new RuntimeException("Hotel not found with id: " + hotelId));
        
        Room room = new Room();
        room.setHotel(hotel);
        room.setNumber(roomNumber);
        room.setAvailable(true);
        room.setTimesBooked(0);
        
        Room saved = roomRepository.save(room);
        return mapToDto(saved);
    }
    
    @Transactional(readOnly = true)
    public List<RoomDto> getAllAvailableRooms() {
        return roomRepository.findByAvailableTrue().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<RoomRecommendationDto> getRecommendedRooms() {
        return roomRepository.findRecommendedRooms().stream()
                .map(this::mapToRecommendationDto)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public void confirmAvailability(Long roomId) {
        // Pessimistic lock для защиты от race condition
        Room room = roomRepository.findByIdWithLock(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));
        
        if (!room.getAvailable()) {
            throw new RuntimeException("Room is not available");
        }
        
        room.setTimesBooked(room.getTimesBooked() + 1);
        roomRepository.save(room);
        
        log.info("Room {} availability confirmed with lock. Times booked: {}", roomId, room.getTimesBooked());
    }
    
    @Transactional
    public void releaseRoom(Long roomId) {
        Room room = roomRepository.findByIdWithLock(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));
        
        if (room.getTimesBooked() > 0) {
            room.setTimesBooked(room.getTimesBooked() - 1);
            roomRepository.save(room);
            log.info("Room {} released with lock. Times booked: {}", roomId, room.getTimesBooked());
        }
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getAllAvailableRooms(Long hotelId) {
        List<Room> rooms;
        if (hotelId != null) {
            rooms = roomRepository.findAvailableByHotelId(hotelId);
        } else {
            rooms = roomRepository.findByAvailableTrue();
        }
        return rooms.stream().map(this::mapToDto).collect(Collectors.toList());
    }
    
    private RoomDto mapToDto(Room room) {
        return new RoomDto(
            room.getId(),
            room.getHotel().getId(),
            room.getHotel().getName(),
            room.getNumber(),
            room.getAvailable(),
            room.getTimesBooked()
        );
    }
    
    private RoomRecommendationDto mapToRecommendationDto(Room room) {
        return new RoomRecommendationDto(
            room.getId(),
            room.getHotel().getId(),
            room.getHotel().getName(),
            room.getNumber(),
            room.getTimesBooked()
        );
    }
}
