package com.smartenglish.auth.converter;

import com.smartenglish.auth.enums.SubscriptionPlan;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SubscriptionPlanConverter implements AttributeConverter<SubscriptionPlan, String> {

    @Override
    public String convertToDatabaseColumn(SubscriptionPlan attribute) {
        if (attribute == null) return null;
        return attribute.name().toLowerCase();
    }

    @Override
    public SubscriptionPlan convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) return null;
        try {
            return SubscriptionPlan.valueOf(dbData.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return SubscriptionPlan.FREE;
        }
    }
}
