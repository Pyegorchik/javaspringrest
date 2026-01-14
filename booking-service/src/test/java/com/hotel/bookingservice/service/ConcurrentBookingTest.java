package com.hotel.bookingservice.service;

import com.hotel.bookingservice.client.HotelServiceClient;
import com.hotel.bookingservice.dto.BookingDto;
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
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
class ConcurrentBookingTest {
    
    @Autowired
    private BookingService bookingService;
    
    @Autowired
    private BookingRepository bookingRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @MockBean
    private HotelServiceClient hotelServiceClient;
    
    private User testUser1;
    private User testUser2;
    
    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        userRepository.deleteAll();
        
        testUser1 = new User();
        testUser1.setUsername("user1");
        testUser1.setPassword("pass");
        testUser1.setRole(User.Role.USER);
        testUser1 = userRepository.save(testUser1);
        
        testUser2 = new User();
        testUser2.setUsername("user2");
        testUser2.setPassword("pass");
        testUser2.setRole(User.Role.USER);
        testUser2 = userRepository.save(testUser2);
    }
    
    @Test
    void concurrentBookings_OnlyOneSucceeds() throws Exception {
        // Given: мокируем что Hotel Service подтверждает только ПЕРВЫЙ запрос
        AtomicInteger confirmCount = new AtomicInteger(0);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString())).thenAnswer(invocation -> {
            int count = confirmCount.getAndIncrement();
            // Только самый первый вызов успешен
            boolean result = count == 0;
            System.out.println("confirmAvailability call #" + count + " -> " + result);
            return result;
        });
        
        CreateBookingRequest request = new CreateBookingRequest();
        request.setRoomId(1L);
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(15));
        request.setAutoSelect(false);
        
        int threadCount = 5;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        
        // When: 5 потоков пытаются забронировать один и тот же номер одновременно
        List<CompletableFuture<Result>> futures = IntStream.range(0, threadCount)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    try {
                        readyLatch.countDown();
                        startLatch.await(); // Все ждут сигнала старта
                        
                        Long userId = (i % 2 == 0) ? testUser1.getId() : testUser2.getId();
                        BookingDto booking = bookingService.createBooking(userId, request, "request-" + i);
                        return new Result(true, booking.getStatus());
                    } catch (Exception e) {
                        System.out.println("Thread " + i + " failed: " + e.getMessage());
                        return new Result(false, "FAILED");
                    }
                }, executor))
                .collect(Collectors.toList());
        
        // Ждём пока все потоки готовы
        readyLatch.await();
        // Стартуем все одновременно
        startLatch.countDown();
        
        // Собираем результаты
        List<Result> results = futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList());
        
        // Then: проверяем результаты
        long successCount = results.stream().filter(r -> r.success).count();
        long confirmedCount = results.stream().filter(r -> "CONFIRMED".equals(r.status)).count();
        long cancelledCount = results.stream().filter(r -> "CANCELLED".equals(r.status)).count();
        long failedCount = results.stream().filter(r -> !r.success).count();
        
        System.out.println("Success: " + successCount + ", Confirmed: " + confirmedCount + 
                          ", Cancelled: " + cancelledCount + ", Failed: " + failedCount);
        
        // Только одно бронирование должно быть CONFIRMED
        assertEquals(1, confirmedCount, "Only one booking should be CONFIRMED");
        
        // Остальные либо CANCELLED, либо выбросили исключение
        assertTrue(cancelledCount + failedCount >= 4, 
                  "At least 4 bookings should be CANCELLED or failed. Got cancelled=" + 
                  cancelledCount + ", failed=" + failedCount);
        
        executor.shutdown();
    }
    
    @Test
    void idempotency_SameRequestIdReturnsSameBooking() {
        // Given
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString())).thenReturn(true);
        
        CreateBookingRequest request = new CreateBookingRequest();
        request.setRoomId(1L);
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(15));
        
        String requestId = "idempotent-request-123";
        
        // When: отправляем один и тот же requestId дважды
        BookingDto booking1 = bookingService.createBooking(testUser1.getId(), request, requestId);
        BookingDto booking2 = bookingService.createBooking(testUser1.getId(), request, requestId);
        
        // Then: возвращается одно и то же бронирование
        assertEquals(booking1.getId(), booking2.getId());
        assertEquals("CONFIRMED", booking1.getStatus());
        assertEquals("CONFIRMED", booking2.getStatus());
        
        // Проверяем что в БД только одна запись с этим requestId
        List<Booking> bookings = bookingRepository.findAll().stream()
                .filter(b -> requestId.equals(b.getRequestId()))
                .collect(Collectors.toList());
        assertEquals(1, bookings.size());
    }
    
    @Test
    void concurrentBookings_DifferentRooms_AllSucceed() throws Exception {
        // Given: все бронирования успешны
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString())).thenReturn(true);
        
        int threadCount = 5;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        
        // When: 5 потоков бронируют РАЗНЫЕ номера
        List<CompletableFuture<BookingDto>> futures = IntStream.range(0, threadCount)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    try {
                        latch.await();
                        
                        CreateBookingRequest req = new CreateBookingRequest();
                        req.setRoomId((long) (i + 1)); // Разные номера
                        req.setStartDate(LocalDate.now().plusDays(10));
                        req.setEndDate(LocalDate.now().plusDays(15));
                        
                        return bookingService.createBooking(testUser1.getId(), req, "request-room-" + i);
                    } catch (Exception e) {
                        return null;
                    }
                }, executor))
                .collect(Collectors.toList());
        
        latch.countDown();
        
        // Then: все бронирования успешны
        List<BookingDto> results = futures.stream()
                .map(CompletableFuture::join)
                .filter(r -> r != null)
                .collect(Collectors.toList());
        
        assertEquals(threadCount, results.size());
        results.forEach(r -> assertEquals("CONFIRMED", r.getStatus()));
        
        executor.shutdown();
    }
    
    // Helper class для результатов
    private static class Result {
        final boolean success;
        final String status;
        
        Result(boolean success, String status) {
            this.success = success;
            this.status = status;
        }
    }
}
