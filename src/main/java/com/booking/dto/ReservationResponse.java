package com.booking.dto;

import com.booking.entity.Reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        String status,
        BigDecimal price,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String notes,
        Long userId,
        String username,
        ResourceResponse resource,
        LocalDateTime createdAt
) {
    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getStatus().name(),
                reservation.getPrice(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getNotes(),
                reservation.getUser().getId(),
                reservation.getUser().getUsername(),
                ResourceResponse.from(reservation.getResource()),
                reservation.getCreatedAt()
        );
    }
}
