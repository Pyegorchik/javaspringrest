package com.hotel.hotelservice.service;

import com.hotel.hotelservice.dto.RoomDto;
import com.hotel.hotelservice.entity.Hotel;
import com.hotel.hotelservice.entity.Room;
import com.hotel.hotelservice.repository.HotelRepository;
import com.hotel.hotelservice.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {
    
    @Mock
    private RoomRepository roomRepository;
    
    @Mock
    private HotelRepository hotelRepository;
    
    @InjectMocks
    private RoomService roomService;
    
    private Hotel hotel;
    private Room room;
    
    @BeforeEach
    void setUp() {
        hotel = new Hotel();
        hotel.setId(1L);
        hotel.setName("Test Hotel");
        hotel.setAddress("Test Address");
        
        room = new Room();
        room.setId(1L);
        room.setHotel(hotel);
        room.setNumber("101");
        room.setAvailable(true);
        room.setTimesBooked(0);
    }
    
    @Test
    void confirmAvailability_Success() {
        // Given
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(roomRepository.save(any(Room.class))).thenReturn(room);
        
        // When
        roomService.confirmAvailability(1L);
        
        // Then
        assertEquals(1, room.getTimesBooked());
        verify(roomRepository, times(1)).save(room);
    }
    
    @Test
    void confirmAvailability_RoomNotAvailable() {
        // Given
        room.setAvailable(false);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        
        // When & Then
        assertThrows(RuntimeException.class, () -> roomService.confirmAvailability(1L));
    }
    
    @Test
    void releaseRoom_Success() {
        // Given
        room.setTimesBooked(5);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(roomRepository.save(any(Room.class))).thenReturn(room);
        
        // When
        roomService.releaseRoom(1L);
        
        // Then
        assertEquals(4, room.getTimesBooked());
        verify(roomRepository, times(1)).save(room);
    }
    
    @Test
    void releaseRoom_ZeroTimesBooked() {
        // Given
        room.setTimesBooked(0);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        
        // When
        roomService.releaseRoom(1L);
        
        // Then
        assertEquals(0, room.getTimesBooked());
        verify(roomRepository, never()).save(any());
    }
}
