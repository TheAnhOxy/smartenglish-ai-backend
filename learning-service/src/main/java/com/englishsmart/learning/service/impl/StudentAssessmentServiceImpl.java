package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.dto.response.StudentAssessmentResponseDTO;
import com.englishsmart.learning.dto.response.StudentAssessmentResponseDTO.RemedialQuizDTO;
import com.englishsmart.learning.dto.response.StudentAssessmentResponseDTO.WeakVocabularyItemDTO;
import com.englishsmart.learning.dto.response.StudentAssessmentResponseDTO.WeaknessDetailDTO;
import com.englishsmart.learning.entity.AttemptAnswer;
import com.englishsmart.learning.entity.LessonProgress;
import com.englishsmart.learning.entity.Question;
import com.englishsmart.learning.entity.SrsState;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.repository.AttemptAnswerRepository;
import com.englishsmart.learning.repository.LessonProgressRepository;
import com.englishsmart.learning.repository.SrsStateRepository;
import com.englishsmart.learning.service.StudentAssessmentService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentAssessmentServiceImpl implements StudentAssessmentService {

    private final LessonProgressRepository lessonProgressRepository;
    private final SrsStateRepository srsStateRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    // Kết quả AI giữ lâu (chỉ tạo lại khi dữ liệu học đổi); bản rule-based (AI lỗi) giữ ngắn để lần sau thử lại AI
    private static final Duration AI_ASSESSMENT_TTL = Duration.ofHours(24);
    private static final Duration FALLBACK_ASSESSMENT_TTL = Duration.ofMinutes(10);

    @Value("${gemini.api-key:${GEMINI_API_KEY:}}")
    private String geminiApiKeysConfig;

    @Value("${gemini.url:https://generativelanguage.googleapis.com/v1beta/models}")
    private String geminiUrl;

    @Value("${gemini.models:${gemini.model:gemini-2.5-flash,gemini-2.5-flash-lite,gemini-2.5-pro,gemini-3.5-flash,gemini-3.1-flash,gemini-2.0-flash,gemini-1.5-flash}}")
    private String geminiModelsConfig;

    @Override
    @Transactional(readOnly = true)
    public StudentAssessmentResponseDTO getStudentAssessment(Long userId) {
        log.info("Auditing learning history and performing AI assessment for userId={}", userId);

        // 1. Audit Lesson Progress
        List<LessonProgress> lessonList = lessonProgressRepository.findByUserId(userId);
        long completedLessonsCount = lessonList.stream()
                .filter(l -> l.getStatus() == LessonProgressStatus.COMPLETED)
                .count();

        // 2. Audit SRS Vocabulary and lapsed items
        List<SrsState> srsStates = srsStateRepository.findTop15ByUserIdOrderByLapsesDesc(userId);
        long totalSrsWords = srsStateRepository.countByUserId(userId);

        List<WeakVocabularyItemDTO> weakVocabList = new ArrayList<>();
        for (SrsState srs : srsStates) {
            int lapses = srs.getLapses() != null ? srs.getLapses() : 0;
            if (lapses > 0 && srs.getDeckCard() != null) {
                String word = srs.getDeckCard().getCustomFront() != null
                        ? srs.getDeckCard().getCustomFront() : "Word #" + srs.getDeckCard().getId();
                String meaning = srs.getDeckCard().getCustomBack() != null
                        ? srs.getDeckCard().getCustomBack() : "";
                weakVocabList.add(WeakVocabularyItemDTO.builder()
                        .word(word)
                        .meaning(meaning)
                        .lapsesCount(lapses)
                        .example("Lapse count: " + lapses + " times during spaced repetition.")
                        .build());
            }
        }

        // 3. Audit Quiz Attempt Answers (failed questions)
        List<AttemptAnswer> wrongAnswers = attemptAnswerRepository
                .findRecentWrongAnswersWithQuestion(userId, PageRequest.of(0, 15));

        // 4. Handle brand new user with no activity yet
        if (completedLessonsCount == 0 && totalSrsWords == 0 && wrongAnswers.isEmpty()) {
            return buildNewUserInitialAssessment();
        }

        // 5. Cache theo "dấu vân tay" dữ liệu học: chưa học gì mới → trả ngay, không gọi lại Gemini
        String cacheKey = "assessment:v1:" + userId + ":"
                + fingerprint(completedLessonsCount, totalSrsWords, weakVocabList, wrongAnswers);
        StudentAssessmentResponseDTO cached = readCache(cacheKey);
        if (cached != null) {
            log.info("Assessment cache hit for userId={}", userId);
            return cached;
        }

        // 6. Build prompt for Gemini AI
        String aiPrompt = buildAuditPrompt(completedLessonsCount, totalSrsWords, weakVocabList, wrongAnswers);

        // 7. Call Gemini AI with model fallback
        try {
            Map<String, Object> aiResponse = callGeminiTextJson(aiPrompt);
            if (aiResponse != null && !aiResponse.isEmpty()) {
                StudentAssessmentResponseDTO result = parseAiAssessmentResult(aiResponse, (int) completedLessonsCount, (int) totalSrsWords, wrongAnswers.size(), weakVocabList);
                writeCache(cacheKey, result, AI_ASSESSMENT_TTL);
                return result;
            }
        } catch (Exception e) {
            log.warn("Gemini AI assessment call failed: {}. Falling back to rule-based audit parser.", e.getMessage());
        }

        // 8. Fallback to intelligent rule-based audit if AI call is unavailable
        StudentAssessmentResponseDTO fallback = buildRuleBasedAssessment((int) completedLessonsCount, (int) totalSrsWords, weakVocabList, wrongAnswers);
        writeCache(cacheKey, fallback, FALLBACK_ASSESSMENT_TTL);
        return fallback;
    }

    /** Đổi khi người học hoàn thành bài, thêm từ, quên từ (lapses) hoặc có câu sai mới. */
    private String fingerprint(long completedLessons, long totalWords,
                               List<WeakVocabularyItemDTO> weakVocab, List<AttemptAnswer> wrongAnswers) {
        StringBuilder sb = new StringBuilder().append(completedLessons).append('|').append(totalWords).append('|');
        for (WeakVocabularyItemDTO w : weakVocab) sb.append(w.getWord()).append(':').append(w.getLapsesCount()).append(',');
        sb.append('|');
        for (AttemptAnswer a : wrongAnswers) sb.append(a.getId()).append(',');
        return Integer.toHexString(sb.toString().hashCode());
    }

    private StudentAssessmentResponseDTO readCache(String key) {
        try {
            Object v = redisTemplate.opsForValue().get(key);
            return v instanceof StudentAssessmentResponseDTO dto ? dto : null;
        } catch (Exception e) {
            log.warn("Lỗi đọc Redis cache assessment: {}", e.getMessage());
            return null;
        }
    }

    private void writeCache(String key, StudentAssessmentResponseDTO value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            log.warn("Lỗi ghi Redis cache assessment: {}", e.getMessage());
        }
    }

    private String buildAuditPrompt(long completedLessons, long totalWords,
                                    List<WeakVocabularyItemDTO> weakVocab, List<AttemptAnswer> wrongAnswers) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an expert pedagogical AI English tutor and diagnostic assessor for an English learning system.\n");
        sb.append("Analyze the real student audit data below and produce a diagnostic assessment report with remedial practice.\n\n");
        sb.append("STUDENT PROFILE AUDIT:\n");
        sb.append("- Completed Lessons: ").append(completedLessons).append("\n");
        sb.append("- Total SRS Vocabulary in Memory: ").append(totalWords).append("\n");
        sb.append("- Total Mistakes Logged: ").append(wrongAnswers.size()).append("\n\n");

        if (!weakVocab.isEmpty()) {
            sb.append("WEAK VOCABULARY (frequently forgotten):\n");
            for (WeakVocabularyItemDTO w : weakVocab) {
                sb.append("  * Word: '").append(w.getWord()).append("' (meaning: ").append(w.getMeaning())
                        .append("), forgotten count: ").append(w.getLapsesCount()).append("\n");
            }
            sb.append("\n");
        }

        if (!wrongAnswers.isEmpty()) {
            sb.append("RECENT QUIZ MISTAKES:\n");
            for (AttemptAnswer ans : wrongAnswers) {
                Question q = ans.getQuestion();
                if (q != null) {
                    sb.append("  - Question Type/Tag: ").append(q.getSkillTag() != null ? q.getSkillTag() : "General")
                            .append(", Grammar Point: ").append(q.getGrammarPoint() != null ? q.getGrammarPoint() : "Grammar/Usage")
                            .append("\n    User answered: ").append(ans.getUserAnswer())
                            .append(" | Correct answer: ").append(q.getCorrectAnswer())
                            .append(" | Explanation: ").append(q.getExplanationVi())
                            .append("\n");
                }
            }
            sb.append("\n");
        }

        sb.append("""
            Return a single JSON object with the following structure strictly (NO markdown ticks, NO extra commentary):
            {
              "overallMasteryScore": 75,
              "levelClassification": "B1 - Pre-Intermediate",
              "summaryInsight": "Đánh giá chi tiết bằng tiếng Việt về trình độ hiện tại, chỉ rõ các lỗi học viên hay mắc phải...",
              "strengths": [
                "Khả năng ghi nhớ từ vựng cơ bản",
                "Phản xạ ngữ cảnh tốt"
              ],
              "weaknesses": [
                {
                  "id": "wk_1",
                  "category": "Grammar",
                  "ruleName": "Chia thì Quá khứ đơn vs Hiện tại hoàn thành",
                  "description": "Thường nhầm lẫn việc dùng thì Hiện tại hoàn thành khi có mốc thời gian xác định trong quá khứ.",
                  "mistakeCount": 3,
                  "sampleMistake": "Ví dụ câu sai từ bài thi...",
                  "correctiveRule": "Quy tắc khắc phục..."
                }
              ],
              "remedialQuizzes": [
                {
                  "id": "rem_q1",
                  "question": "Câu hỏi trắc nghiệm tiếng Anh để luyện tập điểm yếu trên...",
                  "options": ["A. ...", "B. ...", "C. ...", "D. ..."],
                  "correctAnswer": "A. ...",
                  "explanation": "Giải thích chi tiết bằng tiếng Việt...",
                  "targetTopic": "Tên chủ đề/lỗi ngữ pháp cần sửa"
                }
              ]
            }
            Ensure you generate 3 to 5 remedial practice questions directly tackling the student's recurring mistakes.
            """);

        return sb.toString();
    }

    private StudentAssessmentResponseDTO parseAiAssessmentResult(
            Map<String, Object> aiMap, int completedLessons, int totalWords, int mistakeCount,
            List<WeakVocabularyItemDTO> weakVocab) {

        int masteryScore = aiMap.containsKey("overallMasteryScore")
                ? ((Number) aiMap.get("overallMasteryScore")).intValue() : 70;
        String level = aiMap.containsKey("levelClassification")
                ? String.valueOf(aiMap.get("levelClassification")) : "A2 - Elementary";
        String summary = aiMap.containsKey("summaryInsight")
                ? String.valueOf(aiMap.get("summaryInsight")) : "Đã hoàn thành phân tích học lực.";

        List<String> strengths = new ArrayList<>();
        if (aiMap.get("strengths") instanceof List<?> list) {
            for (Object item : list) {
                strengths.add(String.valueOf(item));
            }
        }

        List<WeaknessDetailDTO> weaknesses = new ArrayList<>();
        if (aiMap.get("weaknesses") instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    weaknesses.add(WeaknessDetailDTO.builder()
                            .id(safeStr(m, "id", "wk_" + System.currentTimeMillis()))
                            .category(safeStr(m, "category", "Ngữ pháp"))
                            .ruleName(safeStr(m, "ruleName", "Quy tắc sử dụng"))
                            .description(safeStr(m, "description", ""))
                            .mistakeCount(m.containsKey("mistakeCount") && m.get("mistakeCount") instanceof Number n ? n.intValue() : 1)
                            .sampleMistake(safeStr(m, "sampleMistake", ""))
                            .correctiveRule(safeStr(m, "correctiveRule", ""))
                            .build());
                }
            }
        }

        List<RemedialQuizDTO> remedialQuizzes = new ArrayList<>();
        if (aiMap.get("remedialQuizzes") instanceof List<?> list) {
            int qIdx = 1;
            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    List<String> options = new ArrayList<>();
                    if (m.get("options") instanceof List<?> optList) {
                        for (Object o : optList) options.add(String.valueOf(o));
                    }
                    remedialQuizzes.add(RemedialQuizDTO.builder()
                            .id(safeStr(m, "id", "rem_" + (qIdx++)))
                            .question(safeStr(m, "question", ""))
                            .options(options)
                            .correctAnswer(safeStr(m, "correctAnswer", ""))
                            .explanation(safeStr(m, "explanation", ""))
                            .targetTopic(safeStr(m, "targetTopic", "Khắc phục lỗi"))
                            .build());
                }
            }
        }

        return StudentAssessmentResponseDTO.builder()
                .overallMasteryScore(masteryScore)
                .levelClassification(level)
                .summaryInsight(summary)
                .completedLessonsCount(completedLessons)
                .vocabularyReviewedCount(totalWords)
                .totalMistakesRecorded(mistakeCount)
                .weakVocabulary(weakVocab)
                .weaknesses(weaknesses)
                .strengths(strengths)
                .remedialQuizzes(remedialQuizzes)
                .build();
    }

    private StudentAssessmentResponseDTO buildNewUserInitialAssessment() {
        return StudentAssessmentResponseDTO.builder()
                .overallMasteryScore(0)
                .levelClassification("A1 - Mới bắt đầu")
                .summaryInsight("Bạn là học viên mới bắt đầu hành trình cùng SmartEnglish! Hãy hoàn thành bài học đầu tiên và tham gia các bài quiz phản xạ để AI có thể phân tích chính xác phong cách học và điểm mạnh của bạn.")
                .completedLessonsCount(0)
                .vocabularyReviewedCount(0)
                .totalMistakesRecorded(0)
                .weakVocabulary(Collections.emptyList())
                .weaknesses(List.of(
                        WeaknessDetailDTO.builder()
                                .id("wk_start_1")
                                .category("Khởi động")
                                .ruleName("Chưa có lịch sử làm bài")
                                .description("Hệ thống chưa ghi nhận lỗi sai nào. Hãy làm bài tập để kích hoạt trợ lý AI phân tích điểm yếu.")
                                .mistakeCount(0)
                                .sampleMistake("Chưa ghi nhận")
                                .correctiveRule("Bắt đầu với Unit 1 hoặc làm bài kiểm tra nhanh 3 câu bên dưới!")
                                .build()
                ))
                .strengths(List.of(
                        "Tài khoản mới kích hoạt thành công",
                        "Sẵn sàng tiếp thu kiến thức với lộ trình cá nhân hóa"
                ))
                .remedialQuizzes(List.of(
                        RemedialQuizDTO.builder()
                                .id("diag_1")
                                .question("I ______ from Vietnam. Nice to meet you!")
                                .options(List.of("am", "is", "are", "be"))
                                .correctAnswer("am")
                                .explanation("Đại từ chủ ngữ 'I' luôn đi với động từ to be 'am' ở thì hiện tại đơn.")
                                .targetTopic("Động từ To Be cơ bản")
                                .build(),
                        RemedialQuizDTO.builder()
                                .id("diag_2")
                                .question("She ______ English every morning before work.")
                                .options(List.of("practices", "practice", "practicing", "practiced"))
                                .correctAnswer("practices")
                                .explanation("Chủ ngữ số ít 'She' ở thì Hiện tại đơn (thói quen every morning) đi với động từ thêm -s/es.")
                                .targetTopic("Thì Hiện tại đơn")
                                .build(),
                        RemedialQuizDTO.builder()
                                .id("diag_3")
                                .question("Which word is an antonym (từ trái nghĩa) of 'difficult'?")
                                .options(List.of("Hard", "Easy", "Tough", "Heavy"))
                                .correctAnswer("Easy")
                                .explanation("'Difficult' có nghĩa là khó khăn, trái nghĩa với 'Easy' (dễ dàng).")
                                .targetTopic("Từ vựng cơ bản")
                                .build()
                ))
                .build();
    }

    private StudentAssessmentResponseDTO buildRuleBasedAssessment(
            int completedLessons, int totalWords, List<WeakVocabularyItemDTO> weakVocab,
            List<AttemptAnswer> wrongAnswers) {

        int score = Math.max(10, Math.min(95, 50 + completedLessons * 5 - wrongAnswers.size() * 3));
        String level = score > 80 ? "B2 - Upper Intermediate" : (score > 60 ? "B1 - Intermediate" : "A2 - Pre-Intermediate");

        List<WeaknessDetailDTO> weaknesses = new ArrayList<>();
        Map<String, Integer> topicMistakeCounts = new HashMap<>();

        for (AttemptAnswer ans : wrongAnswers) {
            Question q = ans.getQuestion();
            String topic = (q != null && q.getGrammarPoint() != null) ? q.getGrammarPoint() : "Ngữ pháp tổng quát";
            topicMistakeCounts.put(topic, topicMistakeCounts.getOrDefault(topic, 0) + 1);
        }

        int idx = 1;
        for (Map.Entry<String, Integer> entry : topicMistakeCounts.entrySet()) {
            weaknesses.add(WeaknessDetailDTO.builder()
                    .id("wk_rule_" + (idx++))
                    .category("Ngữ pháp / Cấu trúc câu")
                    .ruleName(entry.getKey())
                    .description("Hệ thống ghi nhận bạn đã trả lời chưa chính xác " + entry.getValue() + " lần trong phần kiến thức này.")
                    .mistakeCount(entry.getValue())
                    .sampleMistake("Cần rà soát lại quy tắc và làm bài tập củng cố bên dưới.")
                    .correctiveRule("Ôn lại cấu trúc cốt lõi và làm các bài quiz tương tự để tăng phản xạ.")
                    .build());
        }

        if (weaknesses.isEmpty() && !weakVocab.isEmpty()) {
            weaknesses.add(WeaknessDetailDTO.builder()
                    .id("wk_vocab_1")
                    .category("Từ vựng SRS")
                    .ruleName("Từ vựng hay quên khi lặp lại ngắt quãng")
                    .description("Một số từ vựng có số lần quên (lapses) cao, cần tăng chu kỳ ôn luyện.")
                    .mistakeCount(weakVocab.size())
                    .sampleMistake(weakVocab.get(0).getWord() + " (" + weakVocab.get(0).getMeaning() + ")")
                    .correctiveRule("Sử dụng Flashcard SRS để ôn lại các từ này mỗi ngày.")
                    .build());
        }

        return StudentAssessmentResponseDTO.builder()
                .overallMasteryScore(score)
                .levelClassification(level)
                .summaryInsight("Dựa trên " + completedLessons + " bài học đã hoàn thành và " + wrongAnswers.size() + " câu hỏi trắc nghiệm đã làm, AI nhận thấy bạn đang tiến bộ đều đặn. Hãy tập trung luyện tập các câu hỏi khắc phục bên dưới để nâng cao độ chính xác.")
                .completedLessonsCount(completedLessons)
                .vocabularyReviewedCount(totalWords)
                .totalMistakesRecorded(wrongAnswers.size())
                .weakVocabulary(weakVocab)
                .weaknesses(weaknesses)
                .strengths(List.of(
                        "Duy trì thói quen học tập tích cực",
                        "Nắm vững các mẫu câu đàm thoại thông dụng"
                ))
                .remedialQuizzes(List.of(
                        RemedialQuizDTO.builder()
                                .id("rem_fallback_1")
                                .question("If I ______ enough money, I would travel around the world.")
                                .options(List.of("have", "had", "will have", "would have"))
                                .correctAnswer("had")
                                .explanation("Câu điều kiện loại 2 (giả định không có thật ở hiện tại): Mệnh đề If dùng thì Quá khứ đơn (had).")
                                .targetTopic("Câu điều kiện loại 2")
                                .build(),
                        RemedialQuizDTO.builder()
                                .id("rem_fallback_2")
                                .question("She is very interested ______ learning foreign languages.")
                                .options(List.of("in", "at", "on", "about"))
                                .correctAnswer("in")
                                .explanation("Cụm tính từ đi với giới từ cố định: 'interested in something' (hứng thú với điều gì).")
                                .targetTopic("Giới từ đi kèm tính từ")
                                .build(),
                        RemedialQuizDTO.builder()
                                .id("rem_fallback_3")
                                .question("By the time we arrived at the cinema, the movie ______.")
                                .options(List.of("started", "has started", "had started", "was starting"))
                                .correctAnswer("had started")
                                .explanation("Hành động xảy ra và hoàn tất trước một hành động khác trong quá khứ dùng thì Quá khứ hoàn thành (had started).")
                                .targetTopic("Thì Quá khứ hoàn thành")
                                .build()
                ))
                .build();
    }

    private Map<String, Object> callGeminiTextJson(String promptText) {
        List<String> models = parseConfigList(geminiModelsConfig, List.of(
                "gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro",
                "gemini-3.5-flash", "gemini-3.1-flash", "gemini-2.0-flash", "gemini-1.5-flash"
        ));
        List<String> apiKeys = parseConfigList(geminiApiKeysConfig, Collections.emptyList());

        if (apiKeys.isEmpty()) {
            log.warn("Chưa cấu hình GEMINI_API_KEY trong learning-service, sử dụng phân tích rule-based.");
            return null;
        }

        Map<String, Object> textPart = Map.of("text", promptText);
        Map<String, Object> contents = Map.of("parts", List.of(textPart));
        Map<String, Object> generationConfig = Map.of(
                "temperature", 0.3,
                "maxOutputTokens", 8192,
                "responseMimeType", "application/json"
        );
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(contents),
                "generationConfig", generationConfig
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        for (String modelName : models) {
            for (String apiKey : apiKeys) {
                String maskedKey = apiKey.length() > 8
                        ? apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4)
                        : "***";
                String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, modelName, apiKey);

                log.info("🤖 [Gemini Student Assessment] Calling model='{}' (key: {})...", modelName, maskedKey);
                try {
                    ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
                    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                        JsonNode root = objectMapper.readTree(response.getBody());
                        JsonNode candidates = root.path("candidates");
                        if (candidates.isArray() && !candidates.isEmpty()) {
                            String rawText = candidates.get(0).path("content").path("parts").get(0).path("text").asText();
                            Map<String, Object> parsed = parseJsonObject(rawText);
                            if (parsed != null && !parsed.isEmpty()) {
                                log.info("✨ [Gemini Student Assessment] Successfully generated assessment via model '{}'", modelName);
                                return parsed;
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("⚠️ [Gemini Student Assessment] Model '{}' failed: {}. Trying next...", modelName, e.getMessage());
                }
            }
        }
        return null;
    }

    private Map<String, Object> parseJsonObject(String rawText) {
        if (rawText == null || rawText.isBlank()) return null;
        String cleaned = rawText.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        cleaned = cleaned.trim();

        try {
            return objectMapper.readValue(cleaned, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse JSON Object from Gemini assessment: {}", e.getMessage());
            return null;
        }
    }

    private List<String> parseConfigList(String raw, List<String> defaultValues) {
        if (raw == null || raw.isBlank()) return defaultValues;
        List<String> list = Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
        return list.isEmpty() ? defaultValues : list;
    }

    private String safeStr(Map<?, ?> m, String key, String defaultVal) {
        if (m == null || !m.containsKey(key) || m.get(key) == null) {
            return defaultVal;
        }
        return String.valueOf(m.get(key));
    }
}
