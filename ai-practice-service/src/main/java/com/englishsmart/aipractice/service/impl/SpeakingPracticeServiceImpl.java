package com.englishsmart.aipractice.service.impl;

import com.englishsmart.aipractice.converter.AiPracticeConverter;
import com.englishsmart.aipractice.dto.request.PronunciationEvaluateRequestDTO;
import com.englishsmart.aipractice.dto.request.RoleplayChatRequestDTO;
import com.englishsmart.aipractice.dto.response.PronunciationResultResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayChatResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayScenarioResponseDTO;
import com.englishsmart.aipractice.entity.PronunciationSession;
import com.englishsmart.aipractice.entity.RoleplayScenario;
import com.englishsmart.aipractice.entity.RoleplaySession;
import com.englishsmart.aipractice.enums.SpeakingSessionType;
import com.englishsmart.aipractice.exception.ResourceNotFoundException;
import com.englishsmart.aipractice.repository.PronunciationSessionRepository;
import com.englishsmart.aipractice.repository.RoleplayScenarioRepository;
import com.englishsmart.aipractice.repository.RoleplaySessionRepository;
import com.englishsmart.aipractice.service.GeminiChatService;
import com.englishsmart.aipractice.service.SpeakingPracticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SpeakingPracticeServiceImpl implements SpeakingPracticeService {

    private final PronunciationSessionRepository pronunciationSessionRepository;
    private final RoleplayScenarioRepository roleplayScenarioRepository;
    private final RoleplaySessionRepository roleplaySessionRepository;
    private final AiPracticeConverter aiPracticeConverter;
    private final GeminiChatService geminiChatService;

    @Override
    @Transactional
    public PronunciationResultResponseDTO evaluatePronunciation(Long userId, PronunciationEvaluateRequestDTO request) {
        log.info("Chấm điểm phát âm giọng nói cho userId: {}, targetText: {}", userId, request.getTargetText());

        SpeakingSessionType sessionType = SpeakingSessionType.SINGLE_WORD;
        if (request.getSessionType() != null) {
            try {
                sessionType = SpeakingSessionType.valueOf(request.getSessionType().toUpperCase());
            } catch (Exception ignored) {}
        }

        PronunciationSession session = PronunciationSession.builder()
                .userId(userId)
                .sessionType(sessionType)
                .targetText(request.getTargetText())
                .targetIpa(request.getTargetIpa() != null ? request.getTargetIpa() : "/aɪˈtɪn.ə.rer.i/")
                .audioUrl(request.getAudioUrl() != null ? request.getAudioUrl() : "https://cdn.smartenglish.com/recordings/audio_user_" + userId + ".mp3")
                .overallScore(BigDecimal.valueOf(88.50))
                .accuracyScore(BigDecimal.valueOf(90.00))
                .stressScore(BigDecimal.valueOf(85.00))
                .intonationScore(BigDecimal.valueOf(86.50))
                .fluencyScore(BigDecimal.valueOf(92.00))
                .phonemeErrors(Map.of(
                        "targetPhonemes", List.of("aɪ", "tɪ", "nə", "rer", "i"),
                        "mispronounced", List.of(Map.of("phoneme", "rer", "userAudioScore", 72.0, "tip", "Nhấn trọng âm rõ hơn ở âm tiết thứ 2"))
                ))
                .errorFeedback(List.of(
                        "Độ chính xác phát âm từ đạt 90%. Trọng âm từ chuẩn xác.",
                        "Cần nâng cao hạ giọng nhẹ ở cuối câu để đúng ngữ điệu câu trần thuật."
                ))
                .improvementTips(List.of(
                        "Hãy kéo dài nguyên âm đôi /aɪ/ ở đầu từ.",
                        "Thả lỏng cơ hàm khi phát âm âm tiết /nə/."
                ))
                .nativeComparisonScore(BigDecimal.valueOf(87.00))
                .build();

        session = pronunciationSessionRepository.save(session);
        return aiPracticeConverter.toPronunciationResponse(session);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleplayScenarioResponseDTO> getRoleplayScenarios(String cefrLevel) {
        log.info("Lấy danh sách kịch bản AI Roleplay, cefrLevel: {}", cefrLevel);
        List<RoleplayScenario> scenarios;
        if (cefrLevel != null && !cefrLevel.isBlank()) {
            scenarios = roleplayScenarioRepository.findByCefrLevel(cefrLevel);
        } else {
            scenarios = roleplayScenarioRepository.findAll();
        }
        return scenarios.stream()
                .map(aiPracticeConverter::toRoleplayScenarioResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RoleplayChatResponseDTO chatRoleplayTurn(Long userId, RoleplayChatRequestDTO request) {
        log.info("Luyện thoại AI Roleplay với scenarioId: {} cho userId: {}", request.getScenarioId(), userId);

        RoleplayScenario scenario = roleplayScenarioRepository.findById(request.getScenarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kịch bản AI Roleplay với ID: " + request.getScenarioId()));

        RoleplaySession session;
        if (request.getSessionId() != null) {
            session = roleplaySessionRepository.findByIdAndUserId(request.getSessionId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên hội thoại với ID: " + request.getSessionId()));
            session.setTurnCount((short) (session.getTurnCount() + 2));
            session.setUserTurnCount((short) (session.getUserTurnCount() + 1));
        } else {
            session = RoleplaySession.builder()
                    .scenario(scenario)
                    .userId(userId)
                    .turnCount((short) 2)
                    .userTurnCount((short) 1)
                    .overallScore(BigDecimal.valueOf(92.00))
                    .grammarErrors(0)
                    .vocabSuggestions(1)
                    .conversationGoal(scenario.getAiPersona() != null ? scenario.getAiPersona() : "Luyện hội thoại tự nhiên")
                    .completionRate(BigDecimal.valueOf(10.00))
                    .difficultyRating((short) 3)
                    .build();
        }

        session = roleplaySessionRepository.save(session);

        // Use Gemini AI for a real response
        String systemInstruction = buildRoleplaySystemInstruction(scenario);
        String userText = request.getUserText() != null ? request.getUserText() : "Hello";
        String aiResponseText = geminiChatService.chat(userText, systemInstruction, null);
        if (aiResponseText == null || aiResponseText.isBlank()) {
            aiResponseText = scenario.getOpeningLine() != null
                    ? scenario.getOpeningLine()
                    : "Thank you for your message! How can I help you today?";
        }

        return aiPracticeConverter.toRoleplayChatResponse(session, aiResponseText);
    }

    private String buildRoleplaySystemInstruction(RoleplayScenario scenario) {
        return String.join("\n",
            "You are playing the role of: " + (scenario.getAiPersona() != null ? scenario.getAiPersona() : "a helpful assistant"),
            scenario.getSystemPrompt() != null ? scenario.getSystemPrompt() : "",
            "",
            "IMPORTANT RULES:",
            "1. Stay in character at all times.",
            "2. Respond naturally in English.",
            "3. Keep replies concise (2-4 sentences).",
            "4. Gently correct learner's English if there are errors, then continue the scenario."
        );
    }
}
