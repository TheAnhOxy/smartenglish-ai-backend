package com.smartenglish.auth.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum UserRole {
    ADMIN, TEACHER, STUDENT, GUEST;

    @JsonValue
    public String toValue() {
        return this.name().toLowerCase();
    }

    @JsonCreator
    public static UserRole fromValue(String value) {
        if (value == null || value.trim().isEmpty()) return GUEST;
        try {
            return UserRole.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return GUEST;
        }
    }
}
