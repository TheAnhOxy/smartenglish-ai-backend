package com.smartenglish.auth.converter;

import com.smartenglish.auth.enums.OAuthProvider;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class OAuthProviderConverter implements AttributeConverter<OAuthProvider, String> {

    @Override
    public String convertToDatabaseColumn(OAuthProvider attribute) {
        if (attribute == null) return null;
        return attribute.name().toLowerCase();
    }

    @Override
    public OAuthProvider convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) return null;
        try {
            return OAuthProvider.valueOf(dbData.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return OAuthProvider.GOOGLE;
        }
    }
}
