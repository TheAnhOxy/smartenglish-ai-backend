package com.smartenglish.auth.converter;

import com.smartenglish.auth.enums.VerificationPurpose;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VerificationPurposeConverter implements AttributeConverter<VerificationPurpose, String> {

    @Override
    public String convertToDatabaseColumn(VerificationPurpose attribute) {
        if (attribute == null) return null;
        return attribute.name().toLowerCase();
    }

    @Override
    public VerificationPurpose convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) return null;
        try {
            return VerificationPurpose.valueOf(dbData.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return VerificationPurpose.EMAIL_VERIFY;
        }
    }
}
