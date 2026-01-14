package com.hotel.bookingservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.bookingservice.client.HotelServiceClient;
import com.hotel.bookingservice.dto.CreateBookingRequest;
import com.hotel.bookingservice.entity.Booking;
import com.hotel.bookingservice.entity.User;
import com.hotel.bookingservice.repository.BookingRepository;
import com.hotel.bookingservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private BookingRepository bookingRepository;
    
    @MockBean
    private HotelServiceClient hotelServiceClient;
    
    private User testUser;
    
    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        userRepository.deleteAll();
        
        testUser = new User();
        testUser.setUsername("testuser");
        testUser.setPassword("encoded");
        testUser.setRole(User.Role.USER);
        testUser = userRepository.save(testUser);
    }
    
    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void createBooking_Success() throws Exception {
        // Given
        CreateBookingRequest request = new CreateBookingRequest();
        request.setRoomId(1L);
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(15));
        request.setAutoSelect(false);
        
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString())).thenReturn(true);
        
        // When & Then
        mockMvc.perform(post("/api/booking")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomId").value(1))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }
    
    @Test
    void createBooking_Unauthorized() throws Exception {
        CreateBookingRequest request = new CreateBookingRequest();
        request.setRoomId(1L);
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(15));
        
        mockMvc.perform(post("/api/booking")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
    
    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void createBooking_InvalidDates_BadRequest() throws Exception {
        // Given: endDate раньше startDate
        CreateBookingRequest request = new CreateBookingRequest();
        request.setRoomId(1L);
        request.setStartDate(LocalDate.now().plusDays(20));
        request.setEndDate(LocalDate.now().plusDays(15));
        
        // When & Then
        mockMvc.perform(post("/api/booking")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void getUserBookings_Success() throws Exception {
        // Given
        Booking booking = new Booking();
        booking.setUserId(testUser.getId());
        booking.setRoomId(1L);
        booking.setStartDate(LocalDate.now().plusDays(10));
        booking.setEndDate(LocalDate.now().plusDays(15));
        booking.setStatus(Booking.BookingStatus.CONFIRMED);
        booking.setCreatedAt(LocalDateTime.now());
        booking.setRequestId("test-request-id");
        bookingRepository.save(booking);
        
        // When & Then
        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomId").value(1))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
    }
    
    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void cancelBooking_Success() throws Exception {
        // Given
        Booking booking = new Booking();
        booking.setUserId(testUser.getId());
        booking.setRoomId(1L);
        booking.setStartDate(LocalDate.now().plusDays(10));
        booking.setEndDate(LocalDate.now().plusDays(15));
        booking.setStatus(Booking.BookingStatus.CONFIRMED);
        booking.setCreatedAt(LocalDateTime.now());
        booking.setRequestId("test-request-id");
        booking = bookingRepository.save(booking);
        
        // When & Then
        mockMvc.perform(delete("/api/booking/" + booking.getId()))
                .andExpect(status().isNoContent());
    }
}
