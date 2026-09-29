package com.englishsmart.aipractice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Shared Gemini AI service for ai-practice-service.
 * Handles text-based chat & roleplay AI responses with model fallback.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiChatService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api-key:}")
    private String geminiApiKeysConfig;

    @Value("${gemini.url:https://generativelanguage.googleapis.com/v1beta/models}")
    private String geminiUrl;

    @Value("${gemini.models:gemini-3.5-flash,gemini-3.7-flash,gemini-3.6-flash,gemini-3.1-flash-lite,gemini-2.5-flash}")
    private String geminiModelsConfig;

    /**
     * Send a message to Gemini with optional system instruction.
     * Tries each model/key pair until one succeeds.
     *
     * @param userMessage      The user's input text
     * @param systemInstruction Optional system persona/prompt
     * @param history          Prior conversation turns [{role, content}]
     * @return AI reply text, or null if all models fail
     */
    public String chat(String userMessage, String systemInstruction, List<Map<String, Object>> history) {
        List<String> models = parseList(geminiModelsConfig);
        List<String> apiKeys = parseList(geminiApiKeysConfig);

        if (apiKeys.isEmpty()) {
            log.warn("⚠️ [GeminiChatService] GEMINI_API_KEY chưa được cấu hình. Sử dụng phản hồi AI cơ bản.");
            return generateFallbackReply(userMessage);
        }

        // Build content array
        List<Map<String, Object>> contents = new ArrayList<>();
        if (history != null) {
            for (Map<String, Object> turn : history) {
                contents.add(Map.of(
                    "role", turn.getOrDefault("role", "user"),
                    "parts", List.of(Map.of("text", String.valueOf(turn.getOrDefault("content", ""))))
                ));
            }
        }
        contents.add(Map.of(
            "role", "user",
            "parts", List.of(Map.of("text", userMessage))
        ));

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", contents);
        requestBody.put("generationConfig", Map.of(
            "temperature", 0.7,
            "topK", 40,
            "topP", 0.95,
            "maxOutputTokens", 1024
        ));
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            requestBody.put("systemInstruction", Map.of(
                "parts", List.of(Map.of("text", systemInstruction))
            ));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        for (String model : models) {
            for (String apiKey : apiKeys) {
                String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, model, apiKey);
                try {
                    ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
                    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                        JsonNode root = objectMapper.readTree(response.getBody());
                        String text = root.path("candidates").get(0)
                            .path("content").path("parts").get(0)
                            .path("text").asText(null);
                        if (text != null && !text.isBlank()) {
                            log.info("✨ [GeminiChatService] Model '{}' phản hồi thành công.", model);
                            return text.trim();
                        }
                    }
                } catch (Exception e) {
                    log.warn("⚠️ [GeminiChatService] Model '{}' gặp lỗi: {}", model, e.getMessage());
                }
            }
        }

        log.warn("⚠️ [GeminiChatService] Toàn bộ {} model gặp lỗi kết nối. Chuyển sang phản hồi thông minh dự phòng.", models.size());
        return generateFallbackReply(userMessage);
    }

    private String generateFallbackReply(String userMessage) {
        String msgLower = userMessage != null ? userMessage.toLowerCase().trim() : "";
        if (msgLower.contains("hello") || msgLower.contains("hi") || msgLower.contains("chào")) {
            return "Hello! I am Loxera AI, your 24/7 English companion. How can I help you improve your English today? You can practice chatting, ask for grammar explanations, or translate sentences!";
        }
        if (msgLower.contains("how are you") || msgLower.contains("khỏe không")) {
            return "I'm doing fantastic, thank you for asking! How has your English learning journey been progressing today?";
        }
        if (msgLower.contains("grammar") || msgLower.contains("ngữ pháp") || msgLower.contains("tense")) {
            return "Sure! Let's review English grammar. Could you specify which topic you'd like to practice? For example: Present Perfect Tense, Conditional Sentences, or Relative Clauses?";
        }
        return "Thank you for your message! As your Loxera AI English coach, I'm here to help you communicate naturally. Here is a quick tip: try forming full English sentences and practicing pronunciation with our Speaking AI module!";
    }

    /**
     * Analyze image using Gemini AI Vision API.
     * Takes base64 string of the image and returns JSON string containing detected objects.
     */
    public String analyzeImageVision(String base64Image) {
        List<String> models = parseList(geminiModelsConfig);
        List<String> apiKeys = parseList(geminiApiKeysConfig);

        if (apiKeys.isEmpty() || base64Image == null || base64Image.isBlank()) {
            log.warn("⚠️ [GeminiChatService] GEMINI_API_KEY chưa được cấu hình hoặc ảnh rỗng.");
            return null;
        }

        String cleanBase64 = base64Image.contains(",") ? base64Image.split(",")[1] : base64Image;

        String prompt = "Analyze this image for an English learning app. Identify AT MOST 5 prominent, distinct objects visible in the image (maximum 5 items total). " +
                "For each object, provide: wordEn (English name), wordVi (Vietnamese translation), ipaUs (US IPA), partOfSpeech (e.g. Noun), confidence (0.85 to 0.99), " +
                "x (0-300), y (0-300), width (40-200), height (40-200), sentenceEn (English example sentence), sentenceVi (Vietnamese translation). " +
                "Also provide sceneDescription (1 sentence in Vietnamese) and locationContext (location label). " +
                "Return ONLY valid JSON matching schema: {\"sceneDescription\":\"...\",\"locationContext\":\"...\",\"detectedObjects\":[{\"wordEn\":\"...\",\"wordVi\":\"...\",\"ipaUs\":\"...\",\"partOfSpeech\":\"Noun\",\"confidence\":0.95,\"x\":50,\"y\":80,\"width\":150,\"height\":120,\"sentenceEn\":\"...\",\"sentenceVi\":\"...\"}]}";

        Map<String, Object> inlineData = Map.of(
                "mime_type", "image/jpeg",
                "data", cleanBase64
        );

        Map<String, Object> imagePart = Map.of("inline_data", inlineData);
        Map<String, Object> textPart = Map.of("text", prompt);

        List<Map<String, Object>> parts = List.of(imagePart, textPart);
        List<Map<String, Object>> contents = List.of(Map.of("parts", parts));

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("contents", contents);
        requestBody.put("generationConfig", Map.of(
                "temperature", 0.2,
                "maxOutputTokens", 2048,
                "response_mime_type", "application/json"
        ));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        for (String model : models) {
            for (String apiKey : apiKeys) {
                String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, model, apiKey);
                try {
                    ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
                    if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                        JsonNode root = objectMapper.readTree(response.getBody());
                        String text = root.path("candidates").get(0)
                                .path("content").path("parts").get(0)
                                .path("text").asText(null);
                        if (text != null && !text.isBlank()) {
                            log.info("✨ [GeminiChatService] Gemini Vision API model '{}' nhận diện ảnh thành công!", model);
                            return text.trim();
                        }
                    }
                } catch (Exception e) {
                    log.warn("⚠️ [GeminiChatService] Vision model '{}' gặp lỗi: {}", model, e.getMessage());
                }
            }
        }

        return null;
    }

    /**
     * Generate complete Speaking / Roleplay scenario using Gemini AI in JSON format.
     */
    public Map<String, Object> generateRoleplayScenario(String topicPrompt, String cefrLevel, String category) {
        String targetLevel = (cefrLevel != null && !cefrLevel.isBlank()) ? cefrLevel.toUpperCase() : "B1";
        String targetCategory = (category != null && !category.isBlank()) ? category : "Giao tiếp";

        String systemInstruction = "You are an expert curriculum developer for an English learning application like SEnglish. " +
                "You generate practical, interactive speaking scenarios with AI roleplay dialogue appropriate for CEFR level " + targetLevel + ". " +
                "Output MUST be valid JSON only.";

        String prompt = String.format(
                "Create a complete English Speaking / Roleplay Scenario based on this topic: '%s'.\n" +
                "CEFR Level: %s\nCategory: %s\n\n" +
                "Generate a JSON object matching this schema exactly:\n" +
                "{\n" +
                "  \"titleEn\": \"Short catchy English title (max 50 chars)\",\n" +
                "  \"titleVi\": \"Vietnamese title translation\",\n" +
                "  \"descriptionEn\": \"Detailed 2-3 sentence context description in English explaining who the user is and what the situation is\",\n" +
                "  \"descriptionVi\": \"Vietnamese translation of the context description\",\n" +
                "  \"category\": \"%s\",\n" +
                "  \"cefrLevel\": \"%s\",\n" +
                "  \"partnerName\": \"Natural first name for the AI partner (e.g. Patricia, Alex, Sarah, David)\",\n" +
                "  \"partnerRole\": \"Clear role description (e.g. New Colleague at your company, Friendly Coffee Barista, Hotel Receptionist)\",\n" +
                "  \"openingLine\": \"The very first spoken greeting/question from the AI partner to start the dialogue naturally in English\",\n" +
                "  \"suggestedKeywords\": [\"3 to 5 helpful phrases or keywords the user can say/use in this conversation\"],\n" +
                "  \"userGuideText\": \"Helpful instruction in Vietnamese for the learner (e.g. Lắng nghe câu hỏi của đối tác, sau đó nhấn micro để trả lời...)\",\n" +
                "  \"systemPrompt\": \"Clear persona prompt for the AI to roleplay staying in character, speaking English at CEFR %s level, and keeping replies concise (2-3 sentences)\",\n" +
                "  \"defaultVoice\": \"us_harper\",\n" +
                "  \"defaultSpeed\": \"normal\",\n" +
                "  \"allowAutoEnd\": true\n" +
                "}",
                topicPrompt, targetLevel, targetCategory, targetCategory, targetLevel, targetLevel
        );

        List<String> models = parseList(geminiModelsConfig);
        List<String> apiKeys = parseList(geminiApiKeysConfig);

        if (!apiKeys.isEmpty()) {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
            requestBody.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
            requestBody.put("generationConfig", Map.of(
                    "temperature", 0.4,
                    "maxOutputTokens", 2048,
                    "response_mime_type", "application/json"
            ));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            for (String model : models) {
                for (String apiKey : apiKeys) {
                    String endpoint = String.format("%s/%s:generateContent?key=%s", geminiUrl, model, apiKey);
                    try {
                        ResponseEntity<String> response = restTemplate.exchange(endpoint, HttpMethod.POST, entity, String.class);
                        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                            JsonNode root = objectMapper.readTree(response.getBody());
                            String jsonText = root.path("candidates").get(0)
                                    .path("content").path("parts").get(0)
                                    .path("text").asText(null);
                            if (jsonText != null && !jsonText.isBlank()) {
                                @SuppressWarnings("unchecked")
                                Map<String, Object> map = objectMapper.readValue(jsonText, Map.class);
                                log.info("✨ [GeminiChatService] Sinh kịch bản thành công bằng model '{}'!", model);
                                return map;
                            }
                        }
                    } catch (Exception e) {
                        log.warn("⚠️ [GeminiChatService] Model '{}' gặp lỗi khi sinh kịch bản: {}", model, e.getMessage());
                    }
                }
            }
        }

        // Fallback intelligent template
        log.warn("⚠️ [GeminiChatService] Sử dụng mẫu kịch bản dự phòng cho topic: {}", topicPrompt);
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("titleEn", topicPrompt);
        fallback.put("titleVi", "Kịch bản: " + topicPrompt);
        fallback.put("descriptionEn", "You are practicing conversational English in a realistic everyday situation regarding " + topicPrompt + ".");
        fallback.put("descriptionVi", "Bạn đang luyện tập giao tiếp tiếng Anh trong tình huống thực tế về " + topicPrompt + ".");
        fallback.put("category", targetCategory);
        fallback.put("cefrLevel", targetLevel);
        fallback.put("partnerName", "Alex");
        fallback.put("partnerRole", "English Conversation Partner");
        fallback.put("openingLine", "Hi there! I'm glad we can talk today. Could you tell me a little bit about yourself?");
        fallback.put("suggestedKeywords", List.of("Nice to meet you", "I would like to", "Could you tell me", "Thank you"));
        fallback.put("userGuideText", "Lắng nghe đối tác AI, sau đó bấm vào nút micro để trả lời tự nhiên.");
        fallback.put("systemPrompt", "You are Alex, an encouraging English conversation partner. Speak naturally at " + targetLevel + " level. Keep answers under 3 sentences.");
        fallback.put("defaultVoice", "us_harper");
        fallback.put("defaultSpeed", "normal");
        fallback.put("allowAutoEnd", true);
        return fallback;
    }

    private List<String> parseList(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(s -> !s.isBlank())
            .toList();
    }
}

