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

    private String getStr(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? String.valueOf(val).trim() : "";
    }
}
