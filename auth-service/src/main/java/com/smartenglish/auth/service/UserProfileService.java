package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.request.ChangePasswordRequestDTO;
import com.smartenglish.auth.dto.request.LearningSettingsDTO;
import com.smartenglish.auth.dto.request.UpdateProfileRequestDTO;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;

public interface UserProfileService {

    UserProfileResponseDTO getUserProfile(Long userId);

    UserProfileResponseDTO updateProfile(Long userId, UpdateProfileRequestDTO request);

    void changePassword(Long userId, ChangePasswordRequestDTO request);

    LearningSettingsDTO getLearningSettings(Long userId);

    LearningSettingsDTO updateLearningSettings(Long userId, LearningSettingsDTO request);
}
