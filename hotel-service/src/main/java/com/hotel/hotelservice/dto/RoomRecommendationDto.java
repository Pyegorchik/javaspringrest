package com.hotel.hotelservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoomRecommendationDto {
    private Long roomId;
    private Long hotelId;
    private String hotelName;
    private String roomNumber;
    private Integer timesBooked;
}