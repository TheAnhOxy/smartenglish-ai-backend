package com.smartenglish.auth.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum SubscriptionPlan {
    FREE,
    PREMIUM_MONTHLY,
    PREMIUM_YEARLY,
    LIFETIME,
    STUDENT,
    TEACHER_PRO;

    @JsonValue
    public String toValue() {
        return this.name().toLowerCase();
    }

    @JsonCreator
    public static SubscriptionPlan fromValue(String value) {
        if (value == null || value.trim().isEmpty()) return FREE;
        try {
            return SubscriptionPlan.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return FREE;
        }
    }
}