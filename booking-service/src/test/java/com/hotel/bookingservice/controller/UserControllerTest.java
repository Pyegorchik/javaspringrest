package com.hotel.bookingservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.bookingservice.dto.LoginRequest;
import com.hotel.bookingservice.dto.RegisterRequest;
import com.hotel.bookingservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private UserRepository userRepository;
    
    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }
    
    @Test
    void register_Success() throws Exception {
        RegisterRequest request = new RegisterRequest("newuser", "password123");
        
        mockMvc.perform(post("/api/user/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.username").value("newuser"))
                .andExpect(jsonPath("$.role").value("USER"));
    }
    
    @Test
    void register_DuplicateUsername() throws Exception {
        // First registration
        RegisterRequest request1 = new RegisterRequest("duplicate", "password");
        mockMvc.perform(post("/api/user/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isCreated());
        
        // Second registration with same username - должен вернуть BAD_REQUEST (400)
        RegisterRequest request2 = new RegisterRequest("duplicate", "password");
        mockMvc.perform(post("/api/user/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isBadRequest())  // 400
                .andExpect(jsonPath("$.error").value("Username already exists"));
    }
    
    @Test
    void login_Success() throws Exception {
        // Register user first
        RegisterRequest registerRequest = new RegisterRequest("loginuser", "password123");
        mockMvc.perform(post("/api/user/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)));
        
        // Login
        LoginRequest loginRequest = new LoginRequest("loginuser", "password123");
        mockMvc.perform(post("/api/user/auth")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.username").value("loginuser"));
    }
    
    @Test
    void login_InvalidPassword() throws Exception {
        // Register user
        RegisterRequest registerRequest = new RegisterRequest("testuser", "correctpass");
        mockMvc.perform(post("/api/user/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)));
        
        // Try login with wrong password - должен вернуть BAD_REQUEST (400)
        LoginRequest loginRequest = new LoginRequest("testuser", "wrongpass");
        mockMvc.perform(post("/api/user/auth")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isBadRequest())  // 400
                .andExpect(jsonPath("$.error").value("Invalid username or password"));
    }
    
    @Test
    void login_UserNotFound() throws Exception {
        // Try login without registration
        LoginRequest loginRequest = new LoginRequest("nonexistent", "password");
        mockMvc.perform(post("/api/user/auth")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid username or password"));
    }
}
