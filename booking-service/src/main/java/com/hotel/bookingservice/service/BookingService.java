package com.hotel.bookingservice.service;

import com.hotel.bookingservice.client.HotelServiceClient;
import com.hotel.bookingservice.dto.BookingDto;
import com.hotel.bookingservice.dto.CreateBookingRequest;
import com.hotel.bookingservice.entity.Booking;
import com.hotel.bookingservice.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BookingService {
    
    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    
    private final BookingRepository bookingRepository;
    private final HotelServiceClient hotelServiceClient;
    
    public BookingService(BookingRepository bookingRepository, HotelServiceClient hotelServiceClient) {
        this.bookingRepository = bookingRepository;
        this.hotelServiceClient = hotelServiceClient;
    }
    
    @Transactional
    public BookingDto createBooking(Long userId, CreateBookingRequest request, String requestId) {
        // Идемпотентность: проверяем был ли уже обработан этот requestId
        if (requestId != null && bookingRepository.findByRequestId(requestId).isPresent()) {
            Booking existing = bookingRepository.findByRequestId(requestId).get();
            log.warn("Duplicate request detected: {}, returning existing booking {}", requestId, existing.getId());
            return mapToDto(existing);
        }
        
        // Генерируем requestId если не передан
        if (requestId == null) {
            requestId = UUID.randomUUID().toString();
        }
        
        Long roomId = request.getRoomId();
        
        // Автоподбор комнаты, если autoSelect = true
        if (Boolean.TRUE.equals(request.getAutoSelect())) {
            roomId = selectRecommendedRoom();
        }
        
        if (roomId == null) {
            throw new RuntimeException("No room specified and auto-select failed");
        }
        
        log.info("Creating booking for user {}, room {}, requestId {}", userId, roomId, requestId);
        
        // Шаг 1: Создаём бронирование в статусе PENDING
        Booking booking = new Booking();
        booking.setUserId(userId);
        booking.setRoomId(roomId);
        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setStatus(Booking.BookingStatus.PENDING);
        booking.setCreatedAt(LocalDateTime.now());
        booking.setRequestId(requestId);
        
        Booking savedBooking = bookingRepository.save(booking);
        log.info("Booking {} created in PENDING status", savedBooking.getId());
        
        // Шаг 2: Подтверждаем доступность у Hotel Service (с retry)
        boolean confirmed = false;
        try {
            confirmed = hotelServiceClient.confirmAvailability(roomId, requestId);
        } catch (Exception e) {
            log.error("Failed to confirm availability for room {}: {}", roomId, e.getMessage());
        }
        
        // Шаг 3: Обновляем статус в зависимости от результата
        if (confirmed) {
            savedBooking.setStatus(Booking.BookingStatus.CONFIRMED);
            bookingRepository.save(savedBooking);
            log.info("Booking {} CONFIRMED", savedBooking.getId());
        } else {
            // Компенсация: отменяем бронирование
            savedBooking.setStatus(Booking.BookingStatus.CANCELLED);
            bookingRepository.save(savedBooking);
            log.warn("Booking {} CANCELLED due to unavailability, compensation executed", savedBooking.getId());
            throw new RuntimeException("Room is not available");
        }
        
        return mapToDto(savedBooking);
    }
    
    private Long selectRecommendedRoom() {
        try {
            List<Map<String, Object>> rooms = hotelServiceClient.getRecommendedRooms();
            if (rooms != null && !rooms.isEmpty()) {
                Map<String, Object> firstRoom = rooms.get(0);
                Object roomIdObj = firstRoom.get("roomId");
                if (roomIdObj != null) {
                    return ((Number) roomIdObj).longValue();
                }
            }
        } catch (Exception e) {
            log.error("Failed to get recommended rooms: {}", e.getMessage());
        }
        return null;
    }
    
    @Transactional(readOnly = true)
    public Page<BookingDto> getUserBookings(Long userId, Pageable pageable) {
        Page<Booking> bookings = bookingRepository.findByUserId(userId, pageable);
        return bookings.map(this::mapToDto);
    }
    @Transactional(readOnly = true)
    public BookingDto getBookingById(Long id, Long userId) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found with id: " + id));
        
        if (!booking.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }
        
        return mapToDto(booking);
    }
    
    @Transactional
    public void cancelBooking(Long id, Long userId) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found with id: " + id));
        
        if (!booking.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }
        
        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new RuntimeException("Booking already cancelled");
        }
        
        // Отменяем бронирование
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        
        // Компенсация: освобождаем номер
        try {
            hotelServiceClient.releaseRoom(booking.getRoomId());
            log.info("Booking {} cancelled, room {} released (compensation)", id, booking.getRoomId());
        } catch (Exception e) {
            log.error("Failed to release room {} after cancellation: {}", booking.getRoomId(), e.getMessage());
        }
    }
    
    private BookingDto mapToDto(Booking booking) {
        return new BookingDto(
                booking.getId(),
                booking.getUserId(),
                booking.getRoomId(),
                booking.getStartDate(),
                booking.getEndDate(),
                booking.getStatus().name()
        );
    }
}
