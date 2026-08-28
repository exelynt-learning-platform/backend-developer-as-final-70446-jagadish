package com.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ReservationStatusUpdateRequest(
        @NotNull(message = "Status is required")
        @Pattern(regexp = "PENDING|CONFIRMED|CANCELLED", message = "Status must be one of PENDING, CONFIRMED, CANCELLED")
        String status
) {
}
