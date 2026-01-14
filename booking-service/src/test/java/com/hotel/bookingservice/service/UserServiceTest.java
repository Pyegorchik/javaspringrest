package com.hotel.bookingservice.service;

import com.hotel.bookingservice.dto.LoginRequest;
import com.hotel.bookingservice.dto.RegisterRequest;
import com.hotel.bookingservice.entity.User;
import com.hotel.bookingservice.repository.UserRepository;
import com.hotel.bookingservice.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private PasswordEncoder passwordEncoder;
    
    @Mock
    private JwtUtil jwtUtil;
    
    @InjectMocks
    private UserService userService;
    
    @Test
    void register_Success() {
        // Given
        RegisterRequest request = new RegisterRequest("testuser", "password123");
        User savedUser = new User(1L, "testuser", "encoded", User.Role.USER);
        
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtUtil.generateToken("testuser", "USER")).thenReturn("token123");
        
        // When
        Map<String, String> result = userService.register(request);
        
        // Then
        assertNotNull(result);
        assertEquals("token123", result.get("token"));
        assertEquals("testuser", result.get("username"));
        assertEquals("USER", result.get("role"));
        verify(userRepository, times(1)).save(any(User.class));
    }
    
    @Test
    void register_UsernameExists() {
        // Given
        RegisterRequest request = new RegisterRequest("existing", "password");
        when(userRepository.existsByUsername("existing")).thenReturn(true);
        
        // When & Then
        assertThrows(RuntimeException.class, () -> userService.register(request));
        verify(userRepository, never()).save(any());
    }
    
    @Test
    void login_Success() {
        // Given
        LoginRequest request = new LoginRequest("testuser", "password123");
        User user = new User(1L, "testuser", "encoded", User.Role.USER);
        
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded")).thenReturn(true);
        when(jwtUtil.generateToken("testuser", "USER")).thenReturn("token123");
        
        // When
        Map<String, String> result = userService.login(request);
        
        // Then
        assertNotNull(result);
        assertEquals("token123", result.get("token"));
    }
    
    @Test
    void login_InvalidPassword() {
        // Given
        LoginRequest request = new LoginRequest("testuser", "wrongpass");
        User user = new User(1L, "testuser", "encoded", User.Role.USER);
        
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpass", "encoded")).thenReturn(false);
        
        // When & Then
        assertThrows(RuntimeException.class, () -> userService.login(request));
    }
    
    @Test
    void login_UserNotFound() {
        // Given
        LoginRequest request = new LoginRequest("unknown", "password");
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());
        
        // When & Then
        assertThrows(RuntimeException.class, () -> userService.login(request));
    }
}
