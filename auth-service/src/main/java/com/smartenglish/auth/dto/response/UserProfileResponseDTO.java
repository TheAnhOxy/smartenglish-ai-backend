package com.smartenglish.auth.dto.response;

import com.smartenglish.auth.dto.request.LearningSettingsDTO;
import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponseDTO {

    private Long id;
    private String email;
    private String username;
    private String phone;
    private String displayName;
    private String avatarUrl;
    private UserRole role;
    private SubscriptionPlan plan;
    private OffsetDateTime planExpiresAt;
    private String bio;
    private String countryCode;
    private String referralCode;
    private Boolean isEmailVerified;
    private Boolean isActive;
    private Boolean onboardingCompleted;
    private OffsetDateTime lastLoginAt;
    private OffsetDateTime createdAt;
    private LearningSettingsDTO learningSettings;
}
