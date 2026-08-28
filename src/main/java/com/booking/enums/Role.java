package com.booking.enums;

import com.booking.exception.InvalidEnumValueException;

public enum Role {
    ADMIN,
    USER;

    public static Role fromString(String value) {
        try {
            return Role.valueOf(value.toUpperCase());
        } catch (Exception e) {
            throw new InvalidEnumValueException("Invalid role: " + value);
        }
    }
}
