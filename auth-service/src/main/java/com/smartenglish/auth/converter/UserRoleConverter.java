package com.smartenglish.auth.converter;

import com.smartenglish.auth.enums.UserRole;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class UserRoleConverter implements AttributeConverter<UserRole, String> {

    @Override
    public String convertToDatabaseColumn(UserRole attribute) {
        if (attribute == null) return null;
        return attribute.name().toLowerCase();
    }

    @Override
    public UserRole convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) return null;
        try {
            return UserRole.valueOf(dbData.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return UserRole.STUDENT;
        }
    }
}
