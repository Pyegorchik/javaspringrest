package com.hotel.hotelservice.service;

import com.hotel.hotelservice.dto.HotelDto;
import com.hotel.hotelservice.entity.Hotel;
import com.hotel.hotelservice.repository.HotelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HotelServiceTest {
    
    @Mock
    private HotelRepository hotelRepository;
    
    @InjectMocks
    private HotelService hotelService;
    
    private Hotel hotel;
    
    @BeforeEach
    void setUp() {
        hotel = new Hotel();
        hotel.setId(1L);
        hotel.setName("Test Hotel");
        hotel.setAddress("Test Address");
    }
    
    @Test
    void createHotel_Success() {
        // Given
        HotelDto hotelDto = new HotelDto(null, "Test Hotel", "Test Address");
        when(hotelRepository.save(any(Hotel.class))).thenReturn(hotel);
        
        // When
        HotelDto result = hotelService.createHotel(hotelDto);
        
        // Then
        assertNotNull(result);
        assertEquals("Test Hotel", result.getName());
        assertEquals("Test Address", result.getAddress());
        verify(hotelRepository, times(1)).save(any(Hotel.class));
    }
    
    @Test
    void getAllHotels_Success() {
        // Given
        Hotel hotel2 = new Hotel();
        hotel2.setId(2L);
        hotel2.setName("Hotel 2");
        hotel2.setAddress("Address 2");
        
        when(hotelRepository.findAll()).thenReturn(Arrays.asList(hotel, hotel2));
        
        // When
        List<HotelDto> results = hotelService.getAllHotels("*","*");
        
        // Then
        assertEquals(2, results.size());
        verify(hotelRepository, times(1)).findAll();
    }
    
    @Test
    void getHotelById_Success() {
        // Given
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        
        // When
        HotelDto result = hotelService.getHotelById(1L);
        
        // Then
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Test Hotel", result.getName());
    }
    
    @Test
    void getHotelById_NotFound() {
        // Given
        when(hotelRepository.findById(999L)).thenReturn(Optional.empty());
        
        // When & Then
        assertThrows(RuntimeException.class, () -> hotelService.getHotelById(999L));
    }
}
