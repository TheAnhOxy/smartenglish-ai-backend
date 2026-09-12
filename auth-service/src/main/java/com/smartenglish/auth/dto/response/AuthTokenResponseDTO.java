package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthTokenResponseDTO {

    private String tokenType;
    private String accessToken;
    private String refreshToken;
    private Long expiresInSec;
    private UserProfileResponseDTO user;
}
