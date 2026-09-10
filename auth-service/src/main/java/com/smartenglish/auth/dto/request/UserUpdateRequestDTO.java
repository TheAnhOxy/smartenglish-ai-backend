package com.smartenglish.auth.dto.request;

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
public class UserUpdateRequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String displayName;
    private String phone;
    private String avatarUrl;
    private UserRole role;
    private SubscriptionPlan plan;
    private OffsetDateTime planExpiresAt;
    private String cefrLevel;
    private String targetGoal;
    private String bio;
    private Boolean isActive;
    private String uiLanguage;
    private String timezone;
}
