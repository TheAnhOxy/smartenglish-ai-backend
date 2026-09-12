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

    @Value("${gemini.models:gemini-2.5-flash,gemini-2.5-flash-lite,gemini-3.5-flash,gemini-3.1-flash-lite,gemini-2.0-flash,gemini-1.5-flash}")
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

    private List<String> parseList(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(s -> !s.isBlank())
            .toList();
    }
}
