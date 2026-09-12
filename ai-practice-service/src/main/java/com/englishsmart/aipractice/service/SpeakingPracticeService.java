package com.englishsmart.aipractice.service;

import com.englishsmart.aipractice.dto.request.PronunciationEvaluateRequestDTO;
import com.englishsmart.aipractice.dto.request.RoleplayChatRequestDTO;
import com.englishsmart.aipractice.dto.response.PronunciationResultResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayChatResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayScenarioResponseDTO;

import java.util.List;

public interface SpeakingPracticeService {

    PronunciationResultResponseDTO evaluatePronunciation(Long userId, PronunciationEvaluateRequestDTO request);

    List<RoleplayScenarioResponseDTO> getRoleplayScenarios(String cefrLevel);

    RoleplayChatResponseDTO chatRoleplayTurn(Long userId, RoleplayChatRequestDTO request);
}
