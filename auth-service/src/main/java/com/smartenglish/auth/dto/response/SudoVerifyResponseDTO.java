package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SudoVerifyResponseDTO {
    private boolean success;
    private int expiresInSeconds;
    private long unlockedAt;
    private String message;
}
