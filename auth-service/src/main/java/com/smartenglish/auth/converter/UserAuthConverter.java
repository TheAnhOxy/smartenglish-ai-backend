package com.smartenglish.auth.converter;

import com.smartenglish.auth.dto.request.LearningSettingsDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserAuthConverter {

    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;

    public User toEntity(RegisterRequestDTO request) {
        String cleanEmail = request.getEmail().trim().toLowerCase();
        String username = request.getUsername();
        if (username == null || username.isBlank()) {
            username = cleanEmail.split("@")[0] + "_" + UUID.randomUUID().toString().substring(0, 6);
        }

        return User.builder()
                .email(cleanEmail)
                .username(username)
                .phone(request.getPhone())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .displayName(request.getDisplayName())
                .role(UserRole.STUDENT)
                .plan(SubscriptionPlan.FREE)
                .cefrLevel(request.getCefrLevel() != null ? request.getCefrLevel() : "A1")
                .targetGoal(request.getTargetGoal() != null ? request.getTargetGoal() : "Cải thiện giao tiếp")
                .uiLanguage("vi")
                .timezone("Asia/Ho_Chi_Minh")
                .ttsVoice("US")
                .ttsSpeed(java.math.BigDecimal.valueOf(1.0))
                .isActive(true)
                .isEmailVerified(false)
                .referralCode("REF_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .dailyGoalXp((short) 50)
                .onboardingCompleted(true)
                .failedLoginAttempts((short) 0)
                .build();
    }

    public UserProfileResponseDTO toProfileResponse(User user) {
        UserProfileResponseDTO dto = modelMapper.map(user, UserProfileResponseDTO.class);
        dto.setLearningSettings(LearningSettingsDTO.builder()
                .cefrLevel(user.getCefrLevel())
                .targetGoal(user.getTargetGoal())
                .dailyGoalXp(user.getDailyGoalXp())
                .uiLanguage(user.getUiLanguage())
                .timezone(user.getTimezone())
                .ttsVoice(user.getTtsVoice())
                .ttsSpeed(user.getTtsSpeed())
                .build());
        return dto;
    }
}
