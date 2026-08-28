package com.booking.enums;

import com.booking.exception.InvalidEnumValueException;

public enum ReservationStatus {
    PENDING,
    CONFIRMED,
    CANCELLED;

    public static ReservationStatus fromString(String value) {
        try {
            return ReservationStatus.valueOf(value.toUpperCase());
        } catch (Exception e) {
            throw new InvalidEnumValueException("Invalid reservation status: " + value + ". Allowed values: PENDING, CONFIRMED, CANCELLED");
        }
    }
}
