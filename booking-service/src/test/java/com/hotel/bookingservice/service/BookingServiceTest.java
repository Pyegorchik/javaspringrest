package com.hotel.bookingservice.service;

import com.hotel.bookingservice.client.HotelServiceClient;
import com.hotel.bookingservice.dto.BookingDto;
import com.hotel.bookingservice.dto.CreateBookingRequest;
import com.hotel.bookingservice.entity.Booking;
import com.hotel.bookingservice.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    
    @Mock
    private BookingRepository bookingRepository;
    
    @Mock
    private HotelServiceClient hotelServiceClient;
    
    @InjectMocks
    private BookingService bookingService;
    
    private CreateBookingRequest request;
    
    @BeforeEach
    void setUp() {
        request = new CreateBookingRequest();
        request.setRoomId(1L);
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(15));
        request.setAutoSelect(false);
    }
    
    @Test
    void createBooking_Success() {
        // Given
        Booking savedBooking = new Booking();
        savedBooking.setId(1L);
        savedBooking.setUserId(1L);
        savedBooking.setRoomId(1L);
        savedBooking.setStatus(Booking.BookingStatus.PENDING);
        
        when(bookingRepository.findByRequestId(any())).thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenReturn(savedBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString())).thenReturn(true);
        
        // When
        BookingDto result = bookingService.createBooking(1L, request, "test-request-1");
        
        // Then
        assertNotNull(result);
        assertEquals("CONFIRMED", result.getStatus());
        verify(hotelServiceClient, times(1)).confirmAvailability(eq(1L), anyString());
        verify(bookingRepository, times(2)).save(any(Booking.class)); // PENDING + CONFIRMED
    }
    
    @Test
    void createBooking_RoomUnavailable_Compensation() {
        // Given
        Booking savedBooking = new Booking();
        savedBooking.setId(1L);
        savedBooking.setUserId(1L);
        savedBooking.setRoomId(1L);
        savedBooking.setStatus(Booking.BookingStatus.PENDING);
        
        when(bookingRepository.findByRequestId(any())).thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenReturn(savedBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString())).thenReturn(false);
        
        // When & Then
        assertThrows(RuntimeException.class, () -> 
            bookingService.createBooking(1L, request, "test-request-2")
        );
        verify(bookingRepository, times(2)).save(any(Booking.class)); // PENDING + CANCELLED
    }
    
    @Test
    void cancelBooking_Success() {
        // Given
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setUserId(1L);
        booking.setRoomId(1L);
        booking.setStatus(Booking.BookingStatus.CONFIRMED);
        
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);
        
        // When
        bookingService.cancelBooking(1L, 1L);
        
        // Then
        assertEquals(Booking.BookingStatus.CANCELLED, booking.getStatus());
        verify(hotelServiceClient, times(1)).releaseRoom(1L);
        verify(bookingRepository, times(1)).save(booking);
    }
    
    @Test
    void cancelBooking_AccessDenied() {
        // Given
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setUserId(1L);
        booking.setStatus(Booking.BookingStatus.CONFIRMED);
        
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        
        // When & Then
        assertThrows(RuntimeException.class, () -> bookingService.cancelBooking(1L, 999L));
        verify(bookingRepository, never()).save(any());
    }
    
    @Test
    void cancelBooking_AlreadyCancelled() {
        // Given
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setUserId(1L);
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        
        // When & Then
        assertThrows(RuntimeException.class, () -> bookingService.cancelBooking(1L, 1L));
    }
}
