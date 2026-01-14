package com.hotel.hotelservice.service;

import com.hotel.hotelservice.dto.HotelDto;
import com.hotel.hotelservice.entity.Hotel;
import com.hotel.hotelservice.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HotelService {
    
    private final HotelRepository hotelRepository;
    
    @Transactional
    public HotelDto createHotel(HotelDto hotelDto) {
        Hotel hotel = new Hotel();
        hotel.setName(hotelDto.getName());
        hotel.setAddress(hotelDto.getAddress());
        
        Hotel saved = hotelRepository.save(hotel);
        return mapToDto(saved);
    }
    
    @Transactional(readOnly = true)
    public List<HotelDto> getAllHotels(String name, String address) {
        return hotelRepository.findByFilters(name, address).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public HotelDto getHotelById(Long id) {
        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Hotel not found with id: " + id));
        return mapToDto(hotel);
    }
    
    private HotelDto mapToDto(Hotel hotel) {
        return new HotelDto(hotel.getId(), hotel.getName(), hotel.getAddress());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRoomStatistics() {
        return hotelRepository.findAll().stream()
                .flatMap(hotel -> hotel.getRooms().stream()
                        .map(room -> {
                            Map<String, Object> stat = new HashMap<>();
                            stat.put("hotelName", hotel.getName());
                            stat.put("roomNumber", room.getNumber());
                            stat.put("timesBooked", room.getTimesBooked());
                            return stat;
                        }))
                .sorted((a, b) -> ((Integer) b.get("timesBooked")).compareTo((Integer) a.get("timesBooked")))
                .limit(10) // Топ-10
                .collect(Collectors.toList());
    }
}