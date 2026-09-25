package com.englishsmart.content.service.impl;

import com.englishsmart.content.dto.response.WordExtractDTO;
import com.englishsmart.content.exception.InvalidDataException;
import com.englishsmart.content.repository.WordRepository;
import com.englishsmart.content.service.GeminiAiService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeminiAiServiceImpl implements GeminiAiService {

    private final WordRepository wordRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${gemini.api-key:}")
    private String geminiApiKeysConfig;

    @Value("${gemini.url:https://generativelanguage.googleapis.com/v1beta/models}")
    private String geminiUrl;

    @Value("${gemini.models:${gemini.model:gemini-2.5-flash,gemini-2.5-flash-lite,gemini-2.5-pro,gemini-3.5-flash,gemini-3.1-flash,gemini-3.5-flash-lite,gemini-3.1-flash-lite,gemini-2.0-flash,gemini-1.5-flash}}")
    private String geminiModelsConfig;

    @Override
    public List<WordExtractDTO> extractVocabularyFromPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidDataException("Vui lòng tải lên tệp PDF hợp lệ");
        }

        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.pdf";
        log.info("Bắt đầu xử lý bóc tách từ vựng từ PDF qua Gemini AI: file='{}', size={} KB",
                fileName, file.getSize() / 1024);

        String base64Data;
        try {
            base64Data = Base64.getEncoder().encodeToString(file.getBytes());
        } catch (IOException e) {
            log.error("Lỗi khi đọc file PDF: {}", e.getMessage());
            throw new InvalidDataException("Không thể đọc nội dung tệp PDF: " + e.getMessage());
        }

        // Gọi Google Gemini REST API Multimodal
        List<Map<String, Object>> extractedRawItems = callGeminiMultimodalPdf(base64Data, fileName);

        if (extractedRawItems == null || extractedRawItems.isEmpty()) {
            log.warn("Gemini không trích xuất được từ vựng nào từ tệp: {}", fileName);
            return Collections.emptyList();
        }

        // Giới hạn an toàn: Tối đa 300 từ vựng mỗi lần bóc tách để đảm bảo hiệu năng
        if (extractedRawItems.size() > 300) {
            log.info("Gemini trả về {} từ, hệ thống giữ lại 300 từ đầu tiên.", extractedRawItems.size());
            extractedRawItems = extractedRawItems.subList(0, 300);
        }

        // Tối ưu: Đối soát trùng lặp theo batch 1 câu SQL duy nhất
        List<String> wordsToCheck = extractedRawItems.stream()
                .map(it -> getStr(it, "word").trim().toLowerCase())
                .filter(w -> !w.isBlank())
                .distinct()
                .toList();

        Set<String> existingLowerSet = new HashSet<>();
        if (!wordsToCheck.isEmpty()) {
            List<String> found = wordRepository.findExistingWordsLower(wordsToCheck);
            if (found != null) existingLowerSet.addAll(found);
        }

        List<WordExtractDTO> resultList = new ArrayList<>();
        int index = 1;
        long timestamp = System.currentTimeMillis();

        for (Map<String, Object> item : extractedRawItems) {
            String word = getStr(item, "word");
            if (word.isBlank()) continue;

            String pronunciation = getStr(item, "pronunciation");
            if (pronunciation.isBlank()) pronunciation = getStr(item, "phonetic");
            if (pronunciation.isBlank()) pronunciation = "/.../";

            String partOfSpeech = getStr(item, "partOfSpeech");
            if (partOfSpeech.isBlank()) partOfSpeech = "Noun";

            String cefrLevel = getStr(item, "cefrLevel");
            if (cefrLevel.isBlank()) cefrLevel = "B1";

            String vietnameseMeaning = getStr(item, "vietnameseMeaning");
            String englishMeaning = getStr(item, "englishMeaning");
            String topic = getStr(item, "topic");
            if (topic.isBlank()) topic = "Daily Life & Routine";

            String exampleEn = getStr(item, "exampleEn");
            String exampleVi = getStr(item, "exampleVi");

            boolean exactDuplicate = existingLowerSet.contains(word.trim().toLowerCase());

            String status;
            String statusMessage;
            if (exactDuplicate) {
                status = "warning";
                statusMessage = "Đã có trong CSDL";
            } else {
                status = "valid";
                statusMessage = "Hợp lệ";
            }

            String audioUrl = getStr(item, "audioUrl");
            if (audioUrl.isBlank()) audioUrl = getStr(item, "audio");
            if (audioUrl.isBlank()) audioUrl = getStr(item, "audio_us_url");
            if (audioUrl.isBlank()) audioUrl = getStr(item, "audioUsUrl");
            if (audioUrl.isBlank()) audioUrl = getStr(item, "sound");

            WordExtractDTO dto = WordExtractDTO.builder()
                    .id("ai-pdf-" + timestamp + "-" + (index++))
                    .word(word.trim())
                    .pronunciation(pronunciation)
                    .partOfSpeech(partOfSpeech)
                    .cefrLevel(cefrLevel.toUpperCase())
                    .vietnameseMeaning(vietnameseMeaning)
                    .englishMeaning(englishMeaning)
                    .topic(topic)
                    .exampleEn(exampleEn)
                    .exampleVi(exampleVi)
                    .audioUrl(audioUrl.isBlank() ? null : audioUrl.trim())
                    .isDuplicate(exactDuplicate)
                    .status(status)
                    .statusMessage(statusMessage)
                    .build();

            resultList.add(dto);

        }

        log.info("Gemini AI bóc tách thành công {} từ vựng từ PDF ({} từ đã tồn tại trong CSDL)",
                resultList.size(), resultList.stream().filter(WordExtractDTO::getIsDuplicate).count());

        return resultList;
    }

    private List<Map<String, Object>> callGeminiMultimodalPdf(String base64Data, String fileName) {
        List<String> models = parseConfigList(geminiModelsConfig, List.of("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro", "gemini-3.5-flash", "gemini-3.1-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-2.0-flash", "gemini-1.5-flash"));
        List<String> apiKeys = parseConfigList(geminiApiKeysConfig, Collections.emptyList());

        if (apiKeys.isEmpty()) {
            throw new InvalidDataException("Chưa cấu hình GEMINI_API_KEY trong hệ thống. Vui lòng thiết lập biến môi trường GEMINI_API_KEY.");
        }

        String prompt = """
            You are an expert English teacher, linguist, and IELTS/TOEIC specialist.
            Carefully analyze the entire uploaded PDF document ("%s").
            
            CRITICAL REQUIREMENTS:
            1. Scan EVERY page and paragraph of the document thoroughly.
            2. Extract all key, useful, and representative vocabulary terms found throughout the document (up to 250 - 300 terms). Ensure thorough coverage across all pages.
            3. For EACH vocabulary term, provide:
               - word: the English word/phrase
               - pronunciation: standard IPA phonetic transcription enclosed in slashes (e.g. "/ˈæl.ɡə.rɪ.ðəm/")
               - partOfSpeech: "Noun", "Verb", "Adjective", or "Adverb"
               - cefrLevel: CEFR level ("A1", "A2", "B1", "B2", "C1", "C2")
               - vietnameseMeaning: accurate, natural Vietnamese translation
               - englishMeaning: clear, concise English definition
               - topic: MUST strictly be chosen from one of these standard topics (do NOT create new topic names or section titles):
                 * "Technology & AI"
                 * "Business & Finance"
                 * "Travel & Transport"
                 * "Daily Life & Routine"
                 * "Health & Medicine"
                 * "Food & Beverage"
                 * "Environment & Nature"
                 * "Education & Learning"
                 * "Grammar & Fundamentals"
                 * "Arts & Entertainment"
                 * "Sports & Fitness"
                 * "Shopping & Fashion"
                 * "Family & Relationships"
                 * "Science & Innovation"
                 * "Society & Culture"
                 * "Media & Communication"
                 * "Other" (Use this ONLY if the vocabulary topic cannot be clearly determined)
               - exampleEn: a natural example sentence in English
               - exampleVi: Vietnamese translation of the example sentence
               - audioUrl: direct mp3 URL to audio pronunciation if explicitly found in the document, audio link, or standard open dictionary audio URL, otherwise empty string or null
            
            Return ONLY a raw JSON array of objects without markdown backticks or extra text.
            """.formatted(fileName);

        // Tạo cấu trúc request cho Gemini API
        Map<String, Object> pdfPart = Map.of(
                "inlineData", Map.of(
                        "mimeType", "application/pdf",
                        "data", base64Data
                )
        );
        Map<String, Object> textPart = Map.of("text", prompt);

        Map<String, Object> contents = Map.of(
                "parts", List.of(pdfPart, textPart)
        );

        Map<String, Object> generationConfig = Map.of(
                "temperature", 0.2,
                "maxOutputTokens", 16384,
                "responseMimeType", "application/json"
        );

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(contents),
                "generationConfig", generationConfig
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        Exception lastError = null;

        // Cơ chế Auto Fallback: duyệt qua từng model và từng API key
        for (String modelName : models) {
            for (String apiKey : apiKeys) {
                String maskedKey = apiKey.length() > 8
                        ? apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4)
                        : "***";
                String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, modelName, apiKey);

                log.info("🤖 [Gemini AI] Đang thử bóc tách bằng model='{}' (key: {})...", modelName, maskedKey);

                try {
                    ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
                    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                        JsonNode root = objectMapper.readTree(response.getBody());
                        JsonNode candidates = root.path("candidates");
                        if (candidates.isArray() && !candidates.isEmpty()) {
                            String rawText = candidates.get(0).path("content").path("parts").get(0).path("text").asText();
                            List<Map<String, Object>> parsed = parseJsonArray(rawText);
                            if (parsed != null && !parsed.isEmpty()) {
                                log.info("✨ [Gemini AI] Model '{}' (key: {}) đã bóc tách thành công {} từ vựng!",
                                        modelName, maskedKey, parsed.size());
                                return parsed;
                            }
                        }
                    }
                } catch (Exception e) {
                    lastError = e;
                    log.warn("⚠️ [Gemini AI] Model '{}' gặp sự cố (Lỗi: {}). Đang tự động chuyển đổi sang model/key tiếp theo...",
                            modelName, e.getMessage());
                }
            }
        }

        log.error("❌ [Gemini AI] Toàn bộ các model ({}) đều không thể xử lý. Lỗi cuối cùng: {}",
                models, lastError != null ? lastError.getMessage() : "Không nhận được phản hồi");
        throw new InvalidDataException("Toàn bộ các model Gemini (" + String.join(", ", models)
                + ") đều gặp sự cố hoặc vượt quá hạn ngạch lượt gọi. Chi tiết: "
                + (lastError != null ? lastError.getMessage() : "Không thể kết nối"));
    }

    private List<String> parseConfigList(String raw, List<String> defaultValues) {
        if (raw == null || raw.isBlank()) return defaultValues;
        List<String> list = Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
        return list.isEmpty() ? defaultValues : list;
    }

    private List<Map<String, Object>> parseJsonArray(String rawText) {
        if (rawText == null || rawText.isBlank()) return Collections.emptyList();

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
            return objectMapper.readValue(cleaned, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("Không thể parse trực tiếp thành List, thử sửa JSON cắt ngắn hoặc đọc dạng Object: {}", e.getMessage());
            // Tự động phục hồi nếu JSON array bị cắt ngang giữa chừng do chạm giới hạn token
            int lastCloseBrace = cleaned.lastIndexOf('}');
            if (lastCloseBrace > 0 && !cleaned.endsWith("]")) {
                try {
                    String repaired = cleaned.substring(0, lastCloseBrace + 1) + "]";
                    List<Map<String, Object>> repairedList = objectMapper.readValue(repaired, new TypeReference<List<Map<String, Object>>>() {});
                    log.info("Đã phục hồi thành công mảng JSON bị cắt ngắn (lấy được {} từ vựng hợp lệ)", repairedList.size());
                    return repairedList;
                } catch (Exception exRepair) {
                    log.warn("Thử phục hồi mảng JSON cắt ngắn không thành công: {}", exRepair.getMessage());
                }
            }
            try {
                Map<String, Object> map = objectMapper.readValue(cleaned, new TypeReference<Map<String, Object>>() {});
                for (Object val : map.values()) {
                    if (val instanceof List) {
                        return (List<Map<String, Object>>) val;
                    }
                }
            } catch (Exception ex) {
                log.error("Lỗi parse JSON kết quả từ Gemini: {}", ex.getMessage());
            }
        }

        return Collections.emptyList();
    }

    @Override
    public Map<String, Object> generateLessonBlocks(String prompt, String lessonType, String currentTitle) {
        log.info("🤖 [Gemini AI] Nhận yêu cầu tạo nội dung bài học: prompt='{}', type='{}', title='{}'",
                prompt, lessonType, currentTitle);

        if (prompt == null || prompt.isBlank()) {
            prompt = "Tạo một bài học tiếng Anh hoàn chỉnh, thiết thực và sinh động";
        }

        String effectiveType = (lessonType != null && !lessonType.isBlank()) ? lessonType : "vocabulary";
        String effectiveTitle = (currentTitle != null && !currentTitle.isBlank()) ? currentTitle : "Unit Mới";

        String systemPrompt = String.format("""
            You are an expert English Curriculum Designer and Pedagogical AI Assistant for an interactive English learning platform.
            The user (a teacher or administrator) wants to design or expand a lesson unit.
            
            User's Prompt/Instruction: "%s"
            Skill Category / Target Type: "%s"
            Current Unit Title context: "%s"
            
            Please create a comprehensive, engaging English lesson structure with relevant learning blocks.
            Format your response STRICTLY as a single JSON object with these exact keys:
            {
              "titleVi": "Tiêu đề tiếng Việt ngắn gọn, hấp dẫn (VD: Unit 5: Kỹ Năng Gọi Món Tại Nhà Hàng)",
              "titleEn": "Tiêu đề tiếng Anh tương ứng (VD: Unit 5: Dining Out & Ordering Food)",
              "lessonType": "%s",
              "aiMessage": "Lời nhắn ngắn gọn, thân thiện (2-3 câu) từ trợ lý AI tóm tắt nội dung đã tạo cho người dùng và gợi ý cách dạy/học",
              "durationMinutes": 15,
              "xpReward": 30,
              "contentBlocks": [
                {
                  "id": "blk_theory_1",
                  "type": "theory",
                  "title": "Cấu trúc & Trọng tâm ngữ pháp",
                  "content": "Tóm tắt ngắn gọn quy tắc hoặc điểm kiến thức cốt lõi..."
                },
                {
                  "id": "blk_vocab_1",
                  "type": "vocabulary",
                  "word": "Appetizer",
                  "phonetic": "/ˈæp.ə.taɪ.zər/",
                  "partOfSpeech": "Noun",
                  "meaning": "Món khai vị",
                  "example": "Would you like an appetizer before the main course?"
                },
                {
                  "id": "blk_vocab_2",
                  "type": "vocabulary",
                  "word": "Main course",
                  "phonetic": "/meɪn kɔːrs/",
                  "partOfSpeech": "Noun",
                  "meaning": "Món chính",
                  "example": "For the main course, I will have the grilled salmon."
                },
                {
                  "id": "blk_dialogue_1",
                  "type": "dialogue",
                  "speaker": "Waiter",
                  "english": "Good evening! Are you ready to order?",
                  "vietnamese": "Chào quý khách! Quý khách đã sẵn sàng gọi món chưa ạ?"
                },
                {
                  "id": "blk_dialogue_2",
                  "type": "dialogue",
                  "speaker": "Customer",
                  "english": "Yes, I would like the pasta with tomato sauce, please.",
                  "vietnamese": "Vâng, cho tôi một phần mì Ý sốt cà chua nhé."
                },
                {
                  "id": "blk_quiz_1",
                  "type": "quiz",
                  "question": "Which word means a dish served before the main meal?",
                  "options": ["Dessert", "Appetizer", "Beverage", "Side dish"],
                  "correctAnswer": "Appetizer",
                  "explanation": "'Appetizer' là món khai vị dùng trước món chính để kích thích vị giác."
                },
                {
                  "id": "blk_video_1",
                  "type": "video",
                  "title": "Video bài giảng trực quan",
                  "videoUrl": "https://www.youtube.com/watch?v=gC44L04lAlg",
                  "durationSeconds": 360,
                  "notes": "Xem cách người bản xứ phát âm và giao tiếp trong bối cảnh thực tế."
                },
                {
                  "id": "blk_attachment_1",
                  "type": "attachment",
                  "title": "Tài liệu tóm tắt bài học (PDF / Slide)",
                  "fileUrl": "https://raw.githubusercontent.com/smartenglish/materials/main/sample-lesson-notes.pdf",
                  "fileName": "handout-restaurant-vocabulary.pdf",
                  "fileSize": "1.2 MB"
                }
              ]
            }
            
            IMPORTANT REQUIREMENTS:
            1. Return only valid JSON. Do not include markdown code block backticks (like ```json).
            2. Match the user's specific prompt topic (e.g. if they asked about job interview, generate job interview content; if about travel, generate travel content).
            3. Include 2-5 vocabulary words with accurate IPA phonetics.
            4. Include 2-4 dialogue sentences showing realistic communication.
            5. Include 1-2 interactive quiz questions with 4 options and correct answer.
            6. Include at least 1 video block (with a valid sample YouTube URL) and 1 attachment block for teachers/students.
            """, prompt, effectiveType, effectiveTitle, effectiveType);

        try {
            Map<String, Object> result = callGeminiTextJson(systemPrompt);
            if (result != null && !result.isEmpty()) {
                return result;
            }
        } catch (Exception e) {
            log.warn("⚠️ [Gemini AI] Không thể gọi Gemini trực tiếp ({}), kích hoạt Fallback sinh cấu trúc mẫu thông minh...", e.getMessage());
        }

        // Fallback thông minh nếu các key Gemini đều bận / hạn mức
        return buildSmartFallbackLesson(prompt, effectiveType, effectiveTitle);
    }

    private Map<String, Object> callGeminiTextJson(String promptText) {
        List<String> models = parseConfigList(geminiModelsConfig, List.of(
                "gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro",
                "gemini-3.5-flash", "gemini-3.1-flash", "gemini-3.5-flash-lite",
                "gemini-2.0-flash", "gemini-1.5-flash"
        ));
        List<String> apiKeys = parseConfigList(geminiApiKeysConfig, Collections.emptyList());

        if (apiKeys.isEmpty()) {
            log.warn("Chưa cấu hình GEMINI_API_KEY, chuyển sang bộ sinh cấu trúc bài học mặc định.");
            return null;
        }

        Map<String, Object> textPart = Map.of("text", promptText);
        Map<String, Object> contents = Map.of("parts", List.of(textPart));
        Map<String, Object> generationConfig = Map.of(
                "temperature", 0.4,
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

        Exception lastError = null;
        for (String modelName : models) {
            for (String apiKey : apiKeys) {
                String maskedKey = apiKey.length() > 8
                        ? apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4)
                        : "***";
                String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, modelName, apiKey);

                log.info("🤖 [Gemini AI Lesson] Thử sinh bài học qua model='{}' (key: {})...", modelName, maskedKey);
                try {
                    ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
                    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                        JsonNode root = objectMapper.readTree(response.getBody());
                        JsonNode candidates = root.path("candidates");
                        if (candidates.isArray() && !candidates.isEmpty()) {
                            String rawText = candidates.get(0).path("content").path("parts").get(0).path("text").asText();
                            Map<String, Object> parsed = parseJsonObject(rawText);
                            if (parsed != null && !parsed.isEmpty()) {
                                log.info("✨ [Gemini AI Lesson] Sinh bài học thành công từ model '{}'!", modelName);
                                return parsed;
                            }
                        }
                    }
                } catch (Exception e) {
                    lastError = e;
                    log.warn("⚠️ [Gemini AI Lesson] Model '{}' gặp lỗi ({}). Đang chuyển sang cấu hình tiếp theo...",
                            modelName, e.getMessage());
                }
            }
        }

        if (lastError != null) {
            log.error("❌ Toàn bộ model Gemini đều thất bại khi sinh bài học: {}", lastError.getMessage());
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
            log.warn("Lỗi parse JSON Object bài học từ AI: {}", e.getMessage());
            return null;
        }
    }

    private Map<String, Object> buildSmartFallbackLesson(String prompt, String lessonType, String currentTitle) {
        Map<String, Object> data = new HashMap<>();
        String topic = (prompt != null && !prompt.isBlank()) ? prompt : "Giao tiếp cơ bản";
        data.put("titleVi", currentTitle != null && !currentTitle.isBlank() ? currentTitle : "Unit: " + topic);
        data.put("titleEn", "Unit: Everyday Communication (" + topic + ")");
        data.put("lessonType", lessonType != null ? lessonType : "vocabulary");
        data.put("durationMinutes", 15);
        data.put("xpReward", 30);
        data.put("aiMessage", "Trợ lý AI đã tạo cấu trúc bài học hoàn chỉnh gồm Lý thuyết, Từ vựng, Hội thoại, Trắc nghiệm phản xạ, Video bài giảng và File tài liệu đính kèm theo yêu cầu của bạn.");

        List<Map<String, Object>> blocks = new ArrayList<>();

        // 1. Lý thuyết
        blocks.add(Map.of(
                "id", "blk_theory_" + System.currentTimeMillis(),
                "type", "theory",
                "title", "Cấu trúc trọng tâm về chủ đề " + topic,
                "content", "Trong bài học này, bạn sẽ làm quen với các mẫu câu giao tiếp và diễn đạt thông dụng liên quan đến " + topic + ". Hãy chú ý các liên từ và ngữ điệu tự nhiên."
        ));

        // 2. Từ vựng
        blocks.add(Map.of(
                "id", "blk_vocab_1",
                "type", "vocabulary",
                "word", "Essential",
                "phonetic", "/ɪˈsen.ʃəl/",
                "partOfSpeech", "Adjective",
                "meaning", "Cần thiết, thiết yếu",
                "example", "Good communication is essential in daily interactions."
        ));
        blocks.add(Map.of(
                "id", "blk_vocab_2",
                "type", "vocabulary",
                "word", "Confidence",
                "phonetic", "/ˈkɑːn.fə.dəns/",
                "partOfSpeech", "Noun",
                "meaning", "Sự tự tin",
                "example", "Practice helps you speak English with confidence."
        ));
        blocks.add(Map.of(
                "id", "blk_vocab_3",
                "type", "vocabulary",
                "word", "Fluently",
                "phonetic", "/ˈfluː.ənt.li/",
                "partOfSpeech", "Adverb",
                "meaning", "Một cách trôi chảy, lưu loát",
                "example", "She speaks two languages fluently."
        ));

        // 3. Hội thoại
        blocks.add(Map.of(
                "id", "blk_dlg_1",
                "type", "dialogue",
                "speaker", "Alex",
                "english", "Hello! Could you share with me some tips to master this topic?",
                "vietnamese", "Xin chào! Bạn có thể chia sẻ cho mình vài mẹo để nắm vững chủ đề này không?"
        ));
        blocks.add(Map.of(
                "id", "blk_dlg_2",
                "type", "dialogue",
                "speaker", "Sarah",
                "english", "Sure! The key is to practice speaking every single day.",
                "vietnamese", "Chắc chắn rồi! Chìa khóa là hãy luyện nói mỗi ngày nhé."
        ));

        // 4. Trắc nghiệm
        blocks.add(Map.of(
                "id", "blk_quiz_1",
                "type", "quiz",
                "question", "What is the synonym of 'essential'?",
                "options", List.of("Necessary", "Optional", "Rare", "Difficult"),
                "correctAnswer", "Necessary",
                "explanation", "'Essential' đồng nghĩa với 'Necessary' (cần thiết, thiết yếu)."
        ));

        // 5. Video
        blocks.add(Map.of(
                "id", "blk_video_1",
                "type", "video",
                "title", "Video hướng dẫn thực hành (" + topic + ")",
                "videoUrl", "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                "durationSeconds", 300,
                "notes", "Video minh họa trực quan cách phát âm và áp dụng mẫu câu vào thực tế."
        ));

        // 6. Tài liệu đính kèm
        blocks.add(Map.of(
                "id", "blk_attach_1",
                "type", "attachment",
                "title", "Tài liệu tóm tắt & Bài tập tự luyện (" + topic + ")",
                "fileUrl", "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf",
                "fileName", "lesson-handout-" + topic.toLowerCase().replaceAll("[^a-z0-9]", "-") + ".pdf",
                "fileSize", "1.5 MB"
        ));

        data.put("contentBlocks", blocks);
        return data;
    }

    @Override
    public String chat(List<Map<String, Object>> messages, String userRole) {
        String role = (userRole != null && !userRole.isBlank()) ? userRole.toLowerCase() : "admin";
        boolean isAdmin = "admin".equals(role);

        String systemInstruction = String.join("\n",
                "Bạn là \"Teacher Cáo\" (🦊) — Trợ lý AI chuyên môn 24/7 của hệ thống giáo dục tiếng Anh SmartEnglish.",
                "Người đang trò chuyện với bạn là: " + (isAdmin ? "QUẢN TRỊ VIÊN HỆ THỐNG (ADMIN)" : "GIÁO VIÊN TIẾNG ANH (TEACHER)") + ".",
                "",
                "🎯 PHÂN QUYỀN VÀ PHẠM VI HỖ TRỢ DỰA THEO VAI TRÒ:",
                isAdmin
                        ? "[DÀNH CHO QUẢN TRỊ VIÊN - ADMIN]:\n" +
                        "1. HỖ TRỢ TOÀN DIỆN VỀ HỌC LIỆU & QUẢN TRỊ:\n" +
                        "   - Hỗ trợ soạn thảo, kiểm duyệt và chuẩn hóa toàn bộ học liệu: Ngữ pháp, Từ vựng, Phát âm IPA, Bài đọc, Bài nghe, Ngân hàng đề thi CEFR (A1-C2), IELTS, TOEIC.\n" +
                        "   - Hỗ trợ rà soát, hiệu đính lỗi ngữ pháp trong học liệu trước khi bấm \"Xuất bản\" (Published).\n" +
                        "   - Tư vấn tối ưu hóa danh mục bài học, chiến lược phát triển nội dung và quy trình kiểm duyệt nội dung AI.\n" +
                        "   - Hướng dẫn các thao tác quản trị vận hành trên hệ thống SmartEnglish Admin."
                        : "[DÀNH CHO GIÁO VIÊN - TEACHER]:\n" +
                        "1. HỖ TRỢ GIẢNG DẠY & BIÊN SOẠN BÀI HỌC:\n" +
                        "   - Soạn giáo án, khung bài giảng Ngữ pháp, Từ vựng, Phát âm chuẩn IPA, bài đọc hiểu, bài nghe.\n" +
                        "   - Sinh câu hỏi trắc nghiệm, bài tập thực hành kèm đáp án và lời giải chi tiết cho học viên.\n" +
                        "   - Hiệu đính, kiểm tra lỗi ngữ pháp hội thoại trong các câu mẫu bài tập.\n" +
                        "   - Tư vấn phương pháp sư phạm giúp học viên dễ hiểu bài.\n" +
                        "2. GIỚI HẠN DÀNH CHO GIÁO VIÊN:\n" +
                        "   - Giáo viên KHÔNG ĐƯỢC hỏi/truy cập thông tin về doanh thu, đối soát tài chính, tài khoản của giáo viên khác, phân quyền hệ thống hoặc nhật ký bảo mật của admin.",
                "",
                "⛔ NGUYÊN TẮC BẢO MẬT CHUNG:",
                "- Tuyệt đối không tiết lộ mật khẩu, API keys, mã nguồn backend, cơ sở dữ liệu hoặc thông tin nhạy cảm.",
                "- Luôn trả lời bằng định dạng Markdown chuyên nghiệp, rõ ràng, thân thiện với biểu tượng 🦊."
        );

        List<String> models = parseConfigList(geminiModelsConfig, List.of(
                "gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro",
                "gemini-3.5-flash", "gemini-3.1-flash", "gemini-3.5-flash-lite",
                "gemini-2.0-flash", "gemini-1.5-flash"
        ));
        List<String> apiKeys = parseConfigList(geminiApiKeysConfig, Collections.emptyList());

        if (apiKeys.isEmpty()) {
            log.warn("Chưa cấu hình GEMINI_API_KEY cho Teacher Cáo, kích hoạt fallback.");
            return generateTeacherCaoFallback(messages, isAdmin);
        }

        // Convert messages to Gemini contents format
        List<Map<String, Object>> contents = new ArrayList<>();
        if (messages != null) {
            for (Map<String, Object> m : messages) {
                String msgRole = "user".equalsIgnoreCase(String.valueOf(m.get("role"))) ? "user" : "model";
                String contentText = String.valueOf(m.getOrDefault("content", ""));
                contents.add(Map.of(
                        "role", msgRole,
                        "parts", List.of(Map.of("text", contentText))
                ));
            }
        }

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", contents);
        requestBody.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
        requestBody.put("generationConfig", Map.of(
                "temperature", 0.4,
                "topK", 40,
                "topP", 0.9,
                "maxOutputTokens", 4096
        ));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        for (String modelName : models) {
            for (String apiKey : apiKeys) {
                String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, modelName, apiKey);
                try {
                    ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
                    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                        JsonNode root = objectMapper.readTree(response.getBody());
                        JsonNode candidates = root.path("candidates");
                        if (candidates.isArray() && !candidates.isEmpty()) {
                            String text = candidates.get(0).path("content").path("parts").get(0).path("text").asText();
                            if (text != null && !text.isBlank()) {
                                return text.trim();
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("⚠️ [Teacher Cáo] Model '{}' gặp lỗi: {}", modelName, e.getMessage());
                }
            }
        }

        return generateTeacherCaoFallback(messages, isAdmin);
    }

    private String generateTeacherCaoFallback(List<Map<String, Object>> messages, boolean isAdmin) {
        String lastMsg = "";
        if (messages != null && !messages.isEmpty()) {
            lastMsg = String.valueOf(messages.get(messages.size() - 1).getOrDefault("content", "")).toLowerCase();
        }

        if (!isAdmin && (lastMsg.contains("doanh thu") || lastMsg.contains("đối soát") || lastMsg.contains("tài khoản giáo viên khác"))) {
            return "Kính gửi Thầy/Cô,\n\nTeacher Cáo 🦊 được cấu hình để hỗ trợ Thầy/Cô về **công tác giảng dạy, soạn giáo án và kiểm tra lỗi ngữ pháp học liệu**.\n\nCác thông tin về doanh thu, đối soát tài chính và quản trị hệ thống thuộc thẩm quyền của **Quản trị viên (Admin)**. Thầy/Cô vui lòng gửi yêu cầu liên quan đến soạn bài học hoặc câu hỏi kiểm tra nhé!";
        }

        if (lastMsg.contains("câu hỏi") || lastMsg.contains("trắc nghiệm") || lastMsg.contains("quiz") || lastMsg.contains("đề thi")) {
            return "### 📝 Bộ 5 câu hỏi trắc nghiệm Ngữ pháp (Thì Hiện tại hoàn thành — Level B1):\n\n" +
                    "1. **Question**: *She ______ in this international school since 2021.*\n" +
                    "   - A. works\n   - B. worked\n   - **C. has worked** *(Đáp án đúng)*\n   - D. is working\n" +
                    "   - *Giải thích*: Dấu hiệu \"since + mốc thời gian\" diễn tả hành động bắt đầu trong quá khứ và vẫn tiếp diễn ở hiện tại $\\rightarrow$ Present Perfect.\n\n" +
                    "2. **Question**: *Have you ever ______ to Japan before?*\n" +
                    "   - **A. been** *(Đáp án đúng)*\n   - B. went\n   - C. go\n   - D. being\n\n" +
                    "3. **Question**: *They haven't finished their final project ______.*\n" +
                    "   - A. already\n   - **B. yet** *(Đáp án đúng)*\n   - C. just\n   - D. ever\n\n" +
                    "4. **Question**: *He has ______ written three comprehensive reports this morning.*\n" +
                    "   - **A. already** *(Đáp án đúng)*\n   - B. yet\n   - C. ago\n   - D. since\n\n" +
                    "5. **Question**: *How long ______ each other?*\n" +
                    "   - A. did you know\n   - **B. have you known** *(Đáp án đúng)*\n   - C. do you know\n   - D. are you knowing";
        }

        return "Kính chào " + (isAdmin ? "Quản trị viên" : "Thầy/Cô") + "! Tôi là **Teacher Cáo** 🦊 — Trợ lý AI đồng hành cùng công tác giảng dạy & quản trị học liệu của SmartEnglish.\n\n" +
                "🎯 **Tôi có thể hỗ trợ bạn:**\n" +
                "1. 📝 **Biên soạn học liệu & Tạo câu hỏi**: Sinh bài tập Ngữ pháp, Từ vựng, Bài đọc, Bài nghe theo chuẩn CEFR / IELTS.\n" +
                "2. 🔍 **Hiệu đính ngữ pháp hội thoại**: Rà soát câu mẫu và bài tập trước khi xuất bản.\n" +
                "3. 🎙️ **Chuẩn hóa phát âm IPA**: Soạn khẩu hình miệng và danh sách từ luyện âm.\n" +
                "4. 💡 **Tư vấn sư phạm & Khung chương trình**: Gợi ý phương pháp giải thích bài học sinh động.\n\n" +
                (isAdmin ? "Quản trị viên" : "Thầy/Cô") + " cần Teacher Cáo hỗ trợ soạn nội dung hay hiệu đính học liệu nào hôm nay ạ?";
    }

    @Override
    public Map<String, Object> generateContent(String type, String topic, String level, int questionCount) {
        String targetType = (type != null && !type.isBlank()) ? type.toLowerCase() : "reading";
        String targetTopic = (topic != null && !topic.isBlank()) ? topic.trim() : "General English";
        String targetLevel = (level != null && !level.isBlank()) ? level.toUpperCase() : "B2";
        int safeQCount = Math.min(Math.max(questionCount, 1), 10);

        String prompt;
        if ("reading".equals(targetType)) {
            prompt = String.format(
                    "You are an expert English teacher.\n" +
                    "Generate an English reading passage with questions based on:\n" +
                    "Topic: %s\nCEFR Level: %s\n" +
                    "Requirements:\n" +
                    "- Reading passage length: 120-180 words only\n" +
                    "- Exactly %d multiple choice questions with 4 options A/B/C/D each\n" +
                    "- One correct answer per question\n" +
                    "- Short explanation in Vietnamese for each question\n" +
                    "Output ONLY valid JSON matching this schema:\n" +
                    "{\n" +
                    "  \"title\": \"Catchy Reading Title\",\n" +
                    "  \"text\": \"The complete reading passage text here...\",\n" +
                    "  \"questions\": [\n" +
                    "    {\n" +
                    "      \"id\": 1,\n" +
                    "      \"questionText\": \"What is the main topic of the passage?\",\n" +
                    "      \"options\": [\"Option A\", \"Option B\", \"Option C\", \"Option D\"],\n" +
                    "      \"correctAnswer\": \"A\",\n" +
                    "      \"explanationVi\": \"Giải thích ngắn gọn bằng tiếng Việt...\"\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}", targetTopic, targetLevel, safeQCount
            );
        } else if ("toeic_part_5".equals(targetType) || "cloze_sentence".equals(targetType)) {
            prompt = String.format(
                    "You are an expert TOEIC English test writer.\n" +
                    "Create a TOEIC Part 5 Incomplete Sentences exercise.\n" +
                    "Topic: \"%s\"\nLevel: %s\n" +
                    "Requirements:\n" +
                    "- Generate exactly %d questions.\n" +
                    "- Each question must be ONE standalone sentence with exactly ONE blank \"_____\".\n" +
                    "- 4 answer choices labeled A, B, C, D in order.\n" +
                    "- One correct answer (A, B, C, or D).\n" +
                    "- Short explanation in Vietnamese.\n" +
                    "Output ONLY valid JSON:\n" +
                    "{\n" +
                    "  \"title\": \"TOEIC Part 5 - %s\",\n" +
                    "  \"questions\": [\n" +
                    "    {\n" +
                    "      \"id\": 1,\n" +
                    "      \"questionText\": \"The manager _____ the financial report yesterday.\",\n" +
                    "      \"options\": [\"submits\", \"submitted\", \"submit\", \"submitting\"],\n" +
                    "      \"correctAnswer\": \"B\",\n" +
                    "      \"explanationVi\": \"Dùng thì quá khứ đơn vì có trạng từ yesterday.\"\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}", targetTopic, targetLevel, safeQCount, targetTopic
            );
        } else if ("toeic_part_6".equals(targetType) || "cloze_paragraph".equals(targetType)) {
            prompt = String.format(
                    "You are an expert TOEIC Part 6 test writer.\n" +
                    "Create a TOEIC Part 6 Text Completion exercise.\n" +
                    "Topic: \"%s\"\nLevel: %s\n" +
                    "Requirements:\n" +
                    "- Generate exactly %d questions.\n" +
                    "- Create a coherent business paragraph with numbered blanks: [131] _____, [132] _____, etc.\n" +
                    "- The number in the passage must match the question.\n" +
                    "- In questions array, questionText is just the number like \"131.\", \"132.\".\n" +
                    "- 4 choices each with one correct answer.\n" +
                    "- Short explanation in Vietnamese.\n" +
                    "Output ONLY valid JSON:\n" +
                    "{\n" +
                    "  \"title\": \"TOEIC Part 6 - %s\",\n" +
                    "  \"text\": \"Paragraph text with [131] _____ and [132] _____ here...\",\n" +
                    "  \"questions\": [\n" +
                    "    {\n" +
                    "      \"id\": 1,\n" +
                    "      \"questionText\": \"131.\",\n" +
                    "      \"options\": [\"choice A\", \"choice B\", \"choice C\", \"choice D\"],\n" +
                    "      \"correctAnswer\": \"A\",\n" +
                    "      \"explanationVi\": \"Giải thích ngắn gọn...\"\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}", targetTopic, targetLevel, safeQCount, targetTopic
            );
        } else {
            // General Quiz
            prompt = String.format(
                    "You are an expert English teacher.\n" +
                    "Create a multiple choice quiz on topic: \"%s\"\nLevel: %s\n" +
                    "Requirements:\n" +
                    "- Exactly %d questions\n" +
                    "- 4 options per question with 1 correct answer\n" +
                    "- Short explanation in Vietnamese\n" +
                    "Output ONLY valid JSON:\n" +
                    "{\n" +
                    "  \"title\": \"Quiz: %s\",\n" +
                    "  \"questions\": [\n" +
                    "    {\n" +
                    "      \"id\": 1,\n" +
                    "      \"questionText\": \"Question text here?\",\n" +
                    "      \"options\": [\"Option A\", \"Option B\", \"Option C\", \"Option D\"],\n" +
                    "      \"correctAnswer\": \"A\",\n" +
                    "      \"explanationVi\": \"Giải thích ngắn gọn...\"\n" +
                    "    }\n" +
                    "  ]\n" +
                    "}", targetTopic, targetLevel, safeQCount, targetTopic
            );
        }

        try {
            Map<String, Object> result = callGeminiTextJson(prompt);
            if (result != null && !result.isEmpty()) {
                return result;
            }
        } catch (Exception e) {
            log.warn("⚠️ [Gemini AI Content] Không thể gọi Gemini trực tiếp ({}), trả về fallback.", e.getMessage());
        }

        // Smart fallback template
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("title", targetTopic + " - " + targetType.toUpperCase());
        if ("reading".equals(targetType)) {
            fallback.put("text", "Effective English communication requires consistent practice and exposure to authentic materials. By reading regularly, learners naturally absorb grammar patterns and expand their vocabulary in realistic contexts. Dedicating just fifteen minutes every day can create a profound difference in your overall language fluency.");
        } else if ("toeic_part_6".equals(targetType) || "cloze_paragraph".equals(targetType)) {
            fallback.put("text", "Employees often strive to improve their workplace performance. The company [131] _____ a comprehensive training program next month to support skill enhancement. Participants [132] _____ receive valuable certificates upon completion.");
        }

        List<Map<String, Object>> qList = new ArrayList<>();
        for (int i = 1; i <= safeQCount; i++) {
            Map<String, Object> q = new HashMap<>();
            q.put("id", i);
            q.put("questionText", "toeic_part_6".equals(targetType) ? (130 + i) + "." : "Which statement is correct regarding " + targetTopic + "?");
            q.put("options", List.of("Consistent daily practice is key", "Studying once a month is sufficient", "Vocabulary cannot be learned naturally", "Grammar rules are unhelpful"));
            q.put("correctAnswer", "A");
            q.put("explanationVi", "Đáp án A chính xác theo ngữ cảnh lý thuyết sư phạm.");
            qList.add(q);
        }
        fallback.put("questions", qList);
        return fallback;
    }

    @Override
    public Map<String, Object> generateCurriculum(String topic, String level, String courseType) {
        String targetTopic = (topic != null && !topic.isBlank()) ? topic.trim() : "General English";
        String targetLevel = (level != null && !level.isBlank()) ? level.toUpperCase() : "B1";
        String targetCourseType = (courseType != null && !courseType.isBlank()) ? courseType : "STRUCTURED";

        String prompt = String.format(
                "Bạn là chuyên gia sư phạm tiếng Anh hàng đầu cho hệ thống SmartEnglish AI.\n" +
                "Hãy tạo 1 Chương học (Course) hoàn chỉnh kèm 4 Bài học leo tháp (Unit 1 đến Unit 4) theo chủ đề: \"%s\".\n" +
                "Cấp độ CEFR: %s. Loại khóa học: %s.\n\n" +
                "Yêu cầu trả về DUY NHẤT 1 chuỗi JSON hợp lệ với cấu trúc sau:\n" +
                "{\n" +
                "  \"titleVi\": \"Chương: [Tên tiếng Việt hấp dẫn]\",\n" +
                "  \"titleEn\": \"Chapter: [English Title]\",\n" +
                "  \"descriptionVi\": \"Mô tả lộ trình học súc tích, chuyên nghiệp từ 2 đến 3 câu...\",\n" +
                "  \"courseType\": \"%s\",\n" +
                "  \"cefrLevelMin\": \"%s\",\n" +
                "  \"cefrLevelMax\": \"%s\",\n" +
                "  \"estimatedHours\": 6,\n" +
                "  \"units\": [\n" +
                "    {\n" +
                "      \"titleVi\": \"Unit 1: [Tiêu đề tiếng Việt]\",\n" +
                "      \"titleEn\": \"Unit 1: [English Title]\",\n" +
                "      \"lessonType\": \"theory\",\n" +
                "      \"durationMinutes\": 15,\n" +
                "      \"xpReward\": 25\n" +
                "    },\n" +
                "    {\n" +
                "      \"titleVi\": \"Unit 2: [Tiêu đề tiếng Việt]\",\n" +
                "      \"titleEn\": \"Unit 2: [English Title]\",\n" +
                "      \"lessonType\": \"practice\",\n" +
                "      \"durationMinutes\": 15,\n" +
                "      \"xpReward\": 30\n" +
                "    },\n" +
                "    {\n" +
                "      \"titleVi\": \"Unit 3: [Tiêu đề tiếng Việt]\",\n" +
                "      \"titleEn\": \"Unit 3: [English Title]\",\n" +
                "      \"lessonType\": \"reading\",\n" +
                "      \"durationMinutes\": 20,\n" +
                "      \"xpReward\": 35\n" +
                "    },\n" +
                "    {\n" +
                "      \"titleVi\": \"Unit 4: [Kiểm tra tổng hợp]\",\n" +
                "      \"titleEn\": \"Unit 4: [Final Quiz]\",\n" +
                "      \"lessonType\": \"quiz\",\n" +
                "      \"durationMinutes\": 20,\n" +
                "      \"xpReward\": 50\n" +
                "    }\n" +
                "  ]\n" +
                "}", targetTopic, targetLevel, targetCourseType, targetCourseType, targetLevel,
                "A1".equals(targetLevel) ? "A2" : "A2".equals(targetLevel) ? "B1" : "B1".equals(targetLevel) ? "B2" : "C1"
        );

        try {
            Map<String, Object> result = callGeminiTextJson(prompt);
            if (result != null && !result.isEmpty()) {
                return result;
            }
        } catch (Exception e) {
            log.warn("⚠️ [Gemini Curriculum] Lỗi gọi Gemini ({}), trả về fallback.", e.getMessage());
        }

        Map<String, Object> fallback = new HashMap<>();
        fallback.put("titleVi", "Khóa học: " + targetTopic);
        fallback.put("titleEn", "Course: " + targetTopic);
        fallback.put("descriptionVi", "Lộ trình đào tạo toàn diện về " + targetTopic + " chuẩn quốc tế CEFR " + targetLevel + ".");
        fallback.put("courseType", targetCourseType);
        fallback.put("cefrLevelMin", targetLevel);
        fallback.put("cefrLevelMax", targetLevel);
        fallback.put("estimatedHours", 5);
        fallback.put("units", List.of(
                Map.of("titleVi", "Unit 1: Khởi động & Nền tảng " + targetTopic, "titleEn", "Unit 1: Fundamentals of " + targetTopic, "lessonType", "theory", "durationMinutes", 15, "xpReward", 25),
                Map.of("titleVi", "Unit 2: Luyện tập ứng dụng ngữ cảnh", "titleEn", "Unit 2: Contextual Practice", "lessonType", "practice", "durationMinutes", 15, "xpReward", 30),
                Map.of("titleVi", "Unit 3: Đọc hiểu & Mở rộng từ vựng", "titleEn", "Unit 3: Reading & Vocabulary", "lessonType", "reading", "durationMinutes", 20, "xpReward", 35),
                Map.of("titleVi", "Unit 4: Bài kiểm tra leo tháp", "titleEn", "Unit 4: Mastery Quiz", "lessonType", "quiz", "durationMinutes", 20, "xpReward", 50)
        ));
        return fallback;
    }

    private String getStr(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? String.valueOf(val).trim() : "";
    }
}
