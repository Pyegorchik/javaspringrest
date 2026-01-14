package com.hotel.hotelservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.hotelservice.dto.HotelDto;
import com.hotel.hotelservice.entity.Hotel;
import com.hotel.hotelservice.entity.Room;
import com.hotel.hotelservice.repository.HotelRepository;
import com.hotel.hotelservice.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HotelServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        roomRepository.deleteAll();
        hotelRepository.deleteAll();
    }

    @Test
    void testCreateHotel() throws Exception {
        HotelDto hotelDto = new HotelDto(null, "Test Hotel", "Test Address");

        mockMvc.perform(post("/api/hotels")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(hotelDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Hotel"))
                .andExpect(jsonPath("$.address").value("Test Address"));
    }

    @Test
    void testGetAllHotels() throws Exception {
        Hotel hotel1 = new Hotel();
        hotel1.setId(1L);
        hotel1.setName("Hotel 1");
        hotel1.setAddress("Address 1");
        Hotel hotel2 = new Hotel();
        hotel2.setId(2L);
        hotel2.setName("Hotel 2");
        hotel2.setAddress("Address 2");
        hotelRepository.save(hotel1);
        hotelRepository.save(hotel2);

        mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Hotel 1"))
                .andExpect(jsonPath("$[1].name").value("Hotel 2"));
    }

    @Test
    void testCreateRoom() throws Exception {
        Hotel hotel1 = new Hotel();
        hotel1.setId(1L);
        hotel1.setName("Hotel 1");
        hotel1.setAddress("Address 1");

        Hotel hotel = hotelRepository.save(hotel1);

        String request = "{\"hotelId\":" + hotel.getId() + ",\"number\":\"101\"}";

        mockMvc.perform(post("/api/rooms")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("101"))
                .andExpect(jsonPath("$.hotelName").value("Test Hotel"));
    }

    @Test
    void testGetRecommendedRooms() throws Exception {
        Hotel hotel1 = new Hotel();
        hotel1.setId(1L);
        hotel1.setName("Hotel 1");
        hotel1.setAddress("Address 1");
        Hotel hotel = hotelRepository.save(hotel1);
        
        Room room1 = new Room(null, hotel, "101", true, 5);
        Room room2 = new Room(null, hotel, "102", true, 2);
        Room room3 = new Room(null, hotel, "103", true, 10);
        
        roomRepository.save(room1);
        roomRepository.save(room2);
        roomRepository.save(room3);

        // Должны быть отсортированы по timesBooked (2, 5, 10)
        mockMvc.perform(get("/api/rooms/recommend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].timesBooked").value(2))
                .andExpect(jsonPath("$[1].timesBooked").value(5))
                .andExpect(jsonPath("$[2].timesBooked").value(10));
    }

    @Test
    void testConfirmAvailability() throws Exception {
        Hotel hotel1 = new Hotel();
        hotel1.setId(1L);
        hotel1.setName("Hotel 1");
        hotel1.setAddress("Address 1");
        Hotel hotel = hotelRepository.save(hotel1);
        Room room = roomRepository.save(new Room(null, hotel, "101", true, 0));

        mockMvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability"))
                .andExpect(status().isOk());

        Room updated = roomRepository.findById(room.getId()).get();
        assert updated.getTimesBooked() == 1;
    }

    @Test
    void testReleaseRoom() throws Exception {
        Hotel hotel1 = new Hotel();
        hotel1.setId(1L);
        hotel1.setName("Hotel 1");
        hotel1.setAddress("Address 1");
        Hotel hotel = hotelRepository.save(hotel1);
        Room room = roomRepository.save(new Room(null, hotel, "101", true, 5));

        mockMvc.perform(post("/api/rooms/" + room.getId() + "/release"))
                .andExpect(status().isOk());

        Room updated = roomRepository.findById(room.getId()).get();
        assert updated.getTimesBooked() == 4;
    }

    @Test
    void testConfirmUnavailableRoom() throws Exception {
        Hotel hotel1 = new Hotel();
        hotel1.setId(1L);
        hotel1.setName("Hotel 1");
        hotel1.setAddress("Address 1");
        Hotel hotel = hotelRepository.save(hotel1);
        
        Room room = roomRepository.save(new Room(null, hotel, "101", false, 0));

        mockMvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability"))
                .andExpect(status().isInternalServerError());
    }
}
