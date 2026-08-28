package com.booking.dto;

import com.booking.entity.Resource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ResourceResponse(
        Long id,
        String name,
        String description,
        String type,
        BigDecimal pricePerHour,
        boolean available,
        Integer maxCapacity,
        LocalDateTime createdAt
) {
    public static ResourceResponse from(Resource resource) {
        return new ResourceResponse(
                resource.getId(),
                resource.getName(),
                resource.getDescription(),
                resource.getType(),
                resource.getPricePerHour(),
                resource.isAvailable(),
                resource.getMaxCapacity(),
                resource.getCreatedAt()
        );
    }
}
