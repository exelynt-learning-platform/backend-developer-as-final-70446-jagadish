package com.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ResourceRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 150, message = "Name must be at most 150 characters")
        String name,

        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        @NotBlank(message = "Type is required")
        @Size(max = 50, message = "Type must be at most 50 characters")
        String type,

        @jakarta.validation.constraints.NotNull(message = "Price per hour is required")
        @Positive(message = "Price per hour must be greater than zero")
        BigDecimal pricePerHour,

        Boolean available,

        Integer maxCapacity
) {
}
