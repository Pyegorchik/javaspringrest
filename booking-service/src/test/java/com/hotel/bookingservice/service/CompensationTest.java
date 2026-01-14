package com.hotel.bookingservice.service;

import com.hotel.bookingservice.client.HotelServiceClient;
import com.hotel.bookingservice.dto.CreateBookingRequest;
import com.hotel.bookingservice.entity.Booking;
import com.hotel.bookingservice.entity.User;
import com.hotel.bookingservice.repository.BookingRepository;
import com.hotel.bookingservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class CompensationTest {
    
    @Autowired
    private BookingService bookingService;
    
    @Autowired
    private BookingRepository bookingRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @MockBean
    private HotelServiceClient hotelServiceClient;
    
    private User testUser;
    
    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        userRepository.deleteAll();
        
        testUser = new User();
        testUser.setUsername("testuser");
        testUser.setPassword("pass");
        testUser.setRole(User.Role.USER);
        testUser = userRepository.save(testUser);
    }
    
    @Test
    void createBooking_HotelServiceFails_CompensationExecuted() {
        // Given: Hotel Service возвращает false (номер недоступен)
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString())).thenReturn(false);
        
        CreateBookingRequest request = new CreateBookingRequest();
        request.setRoomId(1L);
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(15));
        
        // When & Then: должно выброситься исключение
assertThrows(RuntimeException.class, () ->
bookingService.createBooking(testUser.getId(), request, "test-request-1")
);// Проверяем что бронирование создалось в статусе CANCELLED (компенсация)
    Booking booking = bookingRepository.findByRequestId("test-request-1").orElse(null);
    assertNotNull(booking);
    assertEquals(Booking.BookingStatus.CANCELLED, booking.getStatus());
    
    // Verify что confirmAvailability вызывался
    verify(hotelServiceClient, times(1)).confirmAvailability(1L, "test-request-1");
}

@Test
void cancelBooking_ReleasesRoom() {
    // Given: создаём подтверждённое бронирование
    Booking booking = new Booking();
    booking.setUserId(testUser.getId());
    booking.setRoomId(1L);
    booking.setStartDate(LocalDate.now().plusDays(10));
    booking.setEndDate(LocalDate.now().plusDays(15));
    booking.setStatus(Booking.BookingStatus.CONFIRMED);
    booking.setCreatedAt(LocalDateTime.now());
    booking.setRequestId("booking-to-cancel");
    booking = bookingRepository.save(booking);
    
    // When: отменяем бронирование
    bookingService.cancelBooking(booking.getId(), testUser.getId());
    
    // Then: статус изменился на CANCELLED
    Booking cancelled = bookingRepository.findById(booking.getId()).orElseThrow();
    assertEquals(Booking.BookingStatus.CANCELLED, cancelled.getStatus());
    
    // Verify что releaseRoom был вызван (компенсация)
    verify(hotelServiceClient, times(1)).releaseRoom(1L);
}
}
