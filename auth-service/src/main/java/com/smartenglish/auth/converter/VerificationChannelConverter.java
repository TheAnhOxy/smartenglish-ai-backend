package com.smartenglish.auth.converter;

import com.smartenglish.auth.enums.VerificationChannel;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VerificationChannelConverter implements AttributeConverter<VerificationChannel, String> {

    @Override
    public String convertToDatabaseColumn(VerificationChannel attribute) {
        if (attribute == null) return null;
        return attribute.name().toLowerCase();
    }

    @Override
    public VerificationChannel convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) return null;
        try {
            return VerificationChannel.valueOf(dbData.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return VerificationChannel.EMAIL;
        }
    }
}
