package com.englishsmart.apigateway.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenValidationResult {
    private boolean valid;
    private String errorCode;
    private String errorMessage;
    private JwtClaims claims;

    public static TokenValidationResult success(JwtClaims claims) {
        return TokenValidationResult.builder()
                .valid(true)
                .claims(claims)
                .build();
    }

    public static TokenValidationResult failure(String errorCode, String errorMessage) {
        return TokenValidationResult.builder()
                .valid(false)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .build();
    }
}
