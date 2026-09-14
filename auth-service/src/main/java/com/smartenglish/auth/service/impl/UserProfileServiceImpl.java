package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.converter.UserAuthConverter;
import com.smartenglish.auth.dto.request.ChangePasswordRequestDTO;
import com.smartenglish.auth.dto.request.LearningSettingsDTO;
import com.smartenglish.auth.dto.request.UpdateProfileRequestDTO;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.exception.ResourceNotFoundException;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserRepository userRepository;
    private final UserAuthConverter userAuthConverter;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponseDTO getUserProfile(Long userId) {
        User user = findUserById(userId);
        return userAuthConverter.toProfileResponse(user);
    }

    @Override
    @Transactional
    public UserProfileResponseDTO updateProfile(Long userId, UpdateProfileRequestDTO request) {
        log.info("Cập nhật thông tin cá nhân cho userId: {}", userId);
        User user = findUserById(userId);

        if (request.getDisplayName() != null && !request.getDisplayName().isBlank()) {
            user.setDisplayName(request.getDisplayName());
        }
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(request.getAvatarUrl());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }
        if (request.getCountryCode() != null) {
            user.setCountryCode(request.getCountryCode());
        }

        user = userRepository.save(user);
        return userAuthConverter.toProfileResponse(user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequestDTO request) {
        log.info("Đổi mật khẩu cho userId: {}", userId);
        User user = findUserById(userId);

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new InvalidDataException("Mật khẩu hiện tại không chính xác");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public LearningSettingsDTO getLearningSettings(Long userId) {
        User user = findUserById(userId);
        return LearningSettingsDTO.builder()
                .cefrLevel(user.getCefrLevel())
                .targetGoal(user.getTargetGoal())
                .dailyGoalXp(user.getDailyGoalXp())
                .uiLanguage(user.getUiLanguage())
                .timezone(user.getTimezone())
                .ttsVoice(user.getTtsVoice())
                .ttsSpeed(user.getTtsSpeed())
                .build();
    }

    @Override
    @Transactional
    public LearningSettingsDTO updateLearningSettings(Long userId, LearningSettingsDTO request) {
        log.info("Cập nhật thiết lập học tập cho userId: {}", userId);
        User user = findUserById(userId);

        if (request.getCefrLevel() != null) {
            user.setCefrLevel(request.getCefrLevel());
        }
        if (request.getTargetGoal() != null) {
            user.setTargetGoal(request.getTargetGoal());
        }
        if (request.getDailyGoalXp() != null) {
            user.setDailyGoalXp(request.getDailyGoalXp());
        }
        if (request.getUiLanguage() != null) {
            user.setUiLanguage(request.getUiLanguage());
        }
        if (request.getTimezone() != null) {
            user.setTimezone(request.getTimezone());
        }
        if (request.getTtsVoice() != null) {
            user.setTtsVoice(request.getTtsVoice());
        }
        if (request.getTtsSpeed() != null) {
            user.setTtsSpeed(request.getTtsSpeed());
        }

        user = userRepository.save(user);

        return LearningSettingsDTO.builder()
                .cefrLevel(user.getCefrLevel())
                .targetGoal(user.getTargetGoal())
                .dailyGoalXp(user.getDailyGoalXp())
                .uiLanguage(user.getUiLanguage())
                .timezone(user.getTimezone())
                .ttsVoice(user.getTtsVoice())
                .ttsSpeed(user.getTtsSpeed())
                .build();
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin người dùng với ID: " + userId));
    }
}
