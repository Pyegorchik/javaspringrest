package com.hotel.bookingservice.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class CreateBookingRequest {
    private Long roomId;
    
    @NotNull(message = "Start date is required")
    @Future(message = "Start date must be in the future")
    private LocalDate startDate;
    
    @NotNull(message = "End date is required")
    @Future(message = "End date must be in the future")
    private LocalDate endDate;
    
    private Boolean autoSelect;
    
    public CreateBookingRequest() {}
    
    public CreateBookingRequest(Long roomId, LocalDate startDate, LocalDate endDate, Boolean autoSelect) {
        this.roomId = roomId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.autoSelect = autoSelect;
    }
    
    @AssertTrue(message = "End date must be after start date")
    public boolean isValidDateRange() {
        if (startDate == null || endDate == null) {
            return true; // будет поймано @NotNull
        }
        return endDate.isAfter(startDate);
    }
    
    public Long getRoomId() {
        return roomId;
    }
    
    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }
    
    public LocalDate getStartDate() {
        return startDate;
    }
    
    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }
    
    public LocalDate getEndDate() {
        return endDate;
    }
    
    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
    
    public Boolean getAutoSelect() {
        return autoSelect;
    }
    
    public void setAutoSelect(Boolean autoSelect) {
        this.autoSelect = autoSelect;
    }
}
