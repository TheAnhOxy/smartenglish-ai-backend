package com.englishsmart.aipractice.service;

import com.englishsmart.aipractice.dto.request.AiGenerateScenarioRequestDTO;
import com.englishsmart.aipractice.dto.request.PronunciationEvaluateRequestDTO;
import com.englishsmart.aipractice.dto.request.RoleplayChatRequestDTO;
import com.englishsmart.aipractice.dto.request.RoleplayScenarioRequestDTO;
import com.englishsmart.aipractice.dto.response.PronunciationResultResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayChatResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayQuotaResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayScenarioResponseDTO;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface SpeakingPracticeService {

    PronunciationResultResponseDTO evaluatePronunciation(Long userId, PronunciationEvaluateRequestDTO request);

    List<RoleplayScenarioResponseDTO> getRoleplayScenarios(String cefrLevel);

    RoleplayChatResponseDTO chatRoleplayTurn(Long userId, RoleplayChatRequestDTO request);

    RoleplayQuotaResponseDTO getRoleplayQuota(Long userId, Boolean isPremium);

    // ================= ADMIN SCENARIO APIS =================
    Page<RoleplayScenarioResponseDTO> getAdminScenarios(String cefrLevel, String category, String search, Pageable pageable);

    RoleplayScenarioResponseDTO getScenarioById(Long id);

    RoleplayScenarioResponseDTO createScenario(RoleplayScenarioRequestDTO request);

    RoleplayScenarioResponseDTO updateScenario(Long id, RoleplayScenarioRequestDTO request);

    void deleteScenario(Long id);

    Map<String, Object> generateScenarioWithAi(AiGenerateScenarioRequestDTO request);
}
