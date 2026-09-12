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

    private String getStr(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? String.valueOf(val).trim() : "";
    }
}
