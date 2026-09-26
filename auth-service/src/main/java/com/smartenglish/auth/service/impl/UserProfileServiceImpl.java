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
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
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
    @Cacheable(value = "user_profile", key = "#userId")
    public UserProfileResponseDTO getUserProfile(Long userId) {
        User user = findUserById(userId);
        return userAuthConverter.toProfileResponse(user);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "user_profile", key = "#userId"),
            @CacheEvict(value = "users_detail", key = "#userId"),
            @CacheEvict(value = "users_page", allEntries = true)
    })
    public UserProfileResponseDTO updateProfile(Long userId, UpdateProfileRequestDTO request) {
        log.info("Cập nhật thông tin cá nhân cho userId: {}", userId);
        User user = findUserById(userId);

        if (request.getDisplayName() != null && !request.getDisplayName().isBlank()) {
            user.setDisplayName(request.getDisplayName().trim());
        }
        if (request.getAvatarUrl() != null && !request.getAvatarUrl().isBlank()) {
            user.setAvatarUrl(request.getAvatarUrl().trim());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone().trim());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio().trim());
        }
        if (request.getCountryCode() != null && !request.getCountryCode().isBlank()) {
            user.setCountryCode(request.getCountryCode().trim().toUpperCase());
        }
        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            String cleanUsername = request.getUsername().trim();
            if (!cleanUsername.equalsIgnoreCase(user.getUsername())) {
                if (userRepository.existsByUsername(cleanUsername)) {
                    throw new InvalidDataException("Tên người dùng @" + cleanUsername + " đã được sử dụng");
                }
                user.setUsername(cleanUsername);
            }
        }
        if (request.getCefrLevel() != null && !request.getCefrLevel().isBlank()) {
            user.setCefrLevel(request.getCefrLevel().trim().toUpperCase());
        }
        if (request.getTargetGoal() != null && !request.getTargetGoal().isBlank()) {
            user.setTargetGoal(request.getTargetGoal().trim());
        }
        if (request.getDailyGoalXp() != null && request.getDailyGoalXp() > 0) {
            user.setDailyGoalXp(request.getDailyGoalXp());
        }
        if (request.getUiLanguage() != null && !request.getUiLanguage().isBlank()) {
            user.setUiLanguage(request.getUiLanguage().trim().toLowerCase());
        }

        user = userRepository.save(user);
        return userAuthConverter.toProfileResponse(user);
    }

    @Override
    @Transactional
    @CacheEvict(value = "user_profile", key = "#userId")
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
    @Cacheable(value = "user_learning_settings", key = "#userId")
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
    @Caching(evict = {
            @CacheEvict(value = "user_learning_settings", key = "#userId"),
            @CacheEvict(value = "user_profile", key = "#userId")
    })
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
