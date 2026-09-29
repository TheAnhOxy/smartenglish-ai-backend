package com.englishsmart.aipractice.service.impl;

import com.englishsmart.aipractice.converter.AiPracticeConverter;
import com.englishsmart.aipractice.dto.request.PronunciationEvaluateRequestDTO;
import com.englishsmart.aipractice.dto.request.RoleplayChatRequestDTO;
import com.englishsmart.aipractice.dto.response.PronunciationResultResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayQuotaResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayChatResponseDTO;

import com.englishsmart.aipractice.dto.response.RoleplayScenarioResponseDTO;
import com.englishsmart.aipractice.entity.PronunciationSession;
import com.englishsmart.aipractice.entity.RoleplayScenario;
import com.englishsmart.aipractice.entity.RoleplaySession;
import com.englishsmart.aipractice.enums.SpeakingSessionType;
import com.englishsmart.aipractice.exception.ForBiddenException;
import com.englishsmart.aipractice.exception.ResourceNotFoundException;
import com.englishsmart.aipractice.repository.PronunciationSessionRepository;
import com.englishsmart.aipractice.repository.RoleplayScenarioRepository;
import com.englishsmart.aipractice.repository.RoleplaySessionRepository;
import com.englishsmart.aipractice.service.GeminiChatService;
import com.englishsmart.aipractice.service.SpeakingPracticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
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
    private final ModelMapper modelMapper;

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

    public static final int MAX_FREE_DAILY_CHAT_TURNS = 20;
    private final ConcurrentHashMap<String, AtomicInteger> dailySpeakingChatCounts = new ConcurrentHashMap<>();

    private String getDailyKey(Long userId) {
        return (userId != null ? userId : 1L) + ":" + LocalDate.now();
    }

    private int getDailyChatCount(Long userId) {
        String key = getDailyKey(userId);
        return dailySpeakingChatCounts.computeIfAbsent(key, k -> new AtomicInteger(0)).get();
    }

    private int incrementDailyChatCount(Long userId) {
        String key = getDailyKey(userId);
        return dailySpeakingChatCounts.computeIfAbsent(key, k -> new AtomicInteger(0)).incrementAndGet();
    }

    @Override
    @Transactional
    public RoleplayChatResponseDTO chatRoleplayTurn(Long userId, RoleplayChatRequestDTO request) {
        log.info("Luyện thoại AI Roleplay với scenarioId: {} cho userId: {}", request.getScenarioId(), userId);

        boolean isPremium = Boolean.TRUE.equals(request.getIsPremium());
        int currentUsed = getDailyChatCount(userId);

        // Giới hạn người dùng Free chỉ được dùng tối đa 20 lượt chat AI / ngày cho tất cả các bài
        if (!isPremium && currentUsed >= MAX_FREE_DAILY_CHAT_TURNS) {
            log.warn("UserId {} đã dùng hết {} lượt chat AI luyện nói miễn phí trong ngày", userId, MAX_FREE_DAILY_CHAT_TURNS);
            throw new ForBiddenException("Bạn đã dùng hết 20 lượt chat AI luyện nói miễn phí trong ngày (áp dụng cho tất cả bài học). Hãy nâng cấp Premium để đàm thoại không giới hạn!");
        }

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

        int updatedUsed = isPremium ? currentUsed : incrementDailyChatCount(userId);
        RoleplayChatResponseDTO response = aiPracticeConverter.toRoleplayChatResponse(session, aiResponseText);
        response.setDailyLimit(isPremium ? 9999 : MAX_FREE_DAILY_CHAT_TURNS);
        response.setUsedDailyChats(updatedUsed);
        response.setRemainingDailyChats(isPremium ? 9999 : Math.max(0, MAX_FREE_DAILY_CHAT_TURNS - updatedUsed));
        return response;
    }

    @Override
    public RoleplayQuotaResponseDTO getRoleplayQuota(Long userId, Boolean isPremium) {
        boolean premium = Boolean.TRUE.equals(isPremium);
        int used = getDailyChatCount(userId);
        int limit = premium ? 9999 : MAX_FREE_DAILY_CHAT_TURNS;
        int remaining = premium ? 9999 : Math.max(0, limit - used);

        return RoleplayQuotaResponseDTO.builder()
                .userId(userId)
                .dailyLimit(limit)
                .usedDailyChats(used)
                .remainingDailyChats(remaining)
                .isPremium(premium)
                .build();
    }


    private String buildRoleplaySystemInstruction(RoleplayScenario scenario) {
        return String.join("\n",
            "You are playing the role of: " + (scenario.getAiPersona() != null ? scenario.getAiPersona() : "a helpful conversational partner"),
            scenario.getSystemPrompt() != null ? scenario.getSystemPrompt() : "",
            "",
            "IMPORTANT RULES:",
            "1. Stay in character at all times and speak naturally in English.",
            "2. Keep your conversation reply concise and conversational (2-3 sentences).",
            "3. VIETNAMESE FEEDBACK & CORRECTION: If the user makes grammatical, lexical, or phrasing mistakes, provide a brief, polite, and encouraging tip in Vietnamese at the end (e.g. '💡 Góp ý tiếng Việt: [giải thích lỗi và cách diễn đạt tự nhiên hơn]'). If the user speaks well, you may give a short encouraging comment in Vietnamese (e.g. '✨ Diễn đạt rất chuẩn!'). Always maintain a warm, supportive tone."
        );
    }

    // ================= ADMIN SCENARIO APIS =================

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<RoleplayScenarioResponseDTO> getAdminScenarios(
            String cefrLevel, String category, String search, org.springframework.data.domain.Pageable pageable) {
        log.info("Admin lấy danh sách kịch bản Speaking: level='{}', category='{}', search='{}'", cefrLevel, category, search);
        org.springframework.data.domain.Page<RoleplayScenario> page = roleplayScenarioRepository.findScenariosWithFilter(cefrLevel, category, search, pageable);
        return page.map(aiPracticeConverter::toRoleplayScenarioResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public RoleplayScenarioResponseDTO getScenarioById(Long id) {
        RoleplayScenario scenario = roleplayScenarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kịch bản với ID: " + id));
        return aiPracticeConverter.toRoleplayScenarioResponse(scenario);
    }

    @Override
    @Transactional
    public RoleplayScenarioResponseDTO createScenario(com.englishsmart.aipractice.dto.request.RoleplayScenarioRequestDTO request) {
        log.info("Admin tạo kịch bản Speaking mới: {}", request.getTitleEn());
        RoleplayScenario scenario = modelMapper.map(request, RoleplayScenario.class);
        if (scenario.getCategory() == null || scenario.getCategory().isBlank()) {
            scenario.setCategory("Giao tiếp");
        }
        if (scenario.getCefrLevel() != null) {
            scenario.setCefrLevel(scenario.getCefrLevel().toUpperCase());
        } else {
            scenario.setCefrLevel("B1");
        }
        if ((scenario.getAiPersona() == null || scenario.getAiPersona().isBlank()) && scenario.getPartnerName() != null) {
            scenario.setAiPersona(scenario.getPartnerName());
        }
        if (scenario.getDefaultVoice() == null) {
            scenario.setDefaultVoice("us_harper");
        }
        if (scenario.getDefaultSpeed() == null) {
            scenario.setDefaultSpeed("normal");
        }
        if (scenario.getAllowAutoEnd() == null) {
            scenario.setAllowAutoEnd(true);
        }
        if (scenario.getIsPublished() == null) {
            scenario.setIsPublished(true);
        }
        if (scenario.getIsPremium() == null) {
            scenario.setIsPremium(false);
        }

        scenario = roleplayScenarioRepository.save(scenario);
        return aiPracticeConverter.toRoleplayScenarioResponse(scenario);
    }

    @Override
    @Transactional
    public RoleplayScenarioResponseDTO updateScenario(Long id, com.englishsmart.aipractice.dto.request.RoleplayScenarioRequestDTO request) {
        log.info("Admin cập nhật kịch bản Speaking ID: {}", id);
        RoleplayScenario scenario = roleplayScenarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kịch bản với ID: " + id));

        modelMapper.map(request, scenario);
        if (request.getCefrLevel() != null) {
            scenario.setCefrLevel(request.getCefrLevel().toUpperCase());
        }
        if (request.getPartnerName() != null && (scenario.getAiPersona() == null || scenario.getAiPersona().isBlank())) {
            scenario.setAiPersona(request.getPartnerName());
        }

        scenario = roleplayScenarioRepository.save(scenario);
        return aiPracticeConverter.toRoleplayScenarioResponse(scenario);
    }

    @Override
    @Transactional
    public void deleteScenario(Long id) {
        log.info("Admin xóa kịch bản Speaking ID: {}", id);
        RoleplayScenario scenario = roleplayScenarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kịch bản với ID: " + id));
        roleplayScenarioRepository.delete(scenario);
    }

    @Override
    public Map<String, Object> generateScenarioWithAi(com.englishsmart.aipractice.dto.request.AiGenerateScenarioRequestDTO request) {
        log.info("Trợ lý AI Gemini sinh kịch bản cho topic: '{}', level: '{}'", request.getTopicPrompt(), request.getCefrLevel());
        return geminiChatService.generateRoleplayScenario(request.getTopicPrompt(), request.getCefrLevel(), request.getCategory());
    }
}
