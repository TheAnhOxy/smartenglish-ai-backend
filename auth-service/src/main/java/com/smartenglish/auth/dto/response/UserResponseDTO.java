package com.smartenglish.auth.dto.response;

import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String email;
    private String phone;
    private String displayName;
    private String avatarUrl;
    private UserRole role;
    private SubscriptionPlan plan;
    private OffsetDateTime planExpiresAt;
    private String cefrLevel;
    private String targetGoal;
    private String uiLanguage;
    private String timezone;
    private Boolean isActive;
    private Boolean isEmailVerified;
    private String username;
    private String bio;
    private OffsetDateTime lastLoginAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
