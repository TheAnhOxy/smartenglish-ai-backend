package com.englishsmart.aipractice.controller;

import com.englishsmart.aipractice.dto.request.AiChatRequestDTO;
import com.englishsmart.aipractice.dto.response.AiChatResponseDTO;
import com.englishsmart.aipractice.dto.response.ApiResponse;
import com.englishsmart.aipractice.service.GeminiChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * AI Chatbot endpoint — proxies Gemini calls through the backend so the mobile
 * app never needs its own Gemini API key.
 *
 * Gateway route:  POST /api/v1/ai-practice/chat
 * Internal route: POST /ai-practice/chat
 */
@Slf4j
@RestController
@RequestMapping("/ai-practice/chat")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "AI Chatbot (Loxera)", description = "API trợ lý tiếng Anh AI Loxera — gọi Gemini qua backend, không lộ API key lên mobile")
public class AiChatController {

    private final GeminiChatService geminiChatService;

    /**
     * Main chat endpoint consumed by the mobile app.
     * Receives user message + conversation history, returns Gemini AI reply.
     */
    @Operation(
        summary = "Chat với Trợ lý AI Loxera",
        description = "Gửi tin nhắn và nhận phản hồi từ Gemini AI. Hỗ trợ đa lượt (multi-turn) thông qua trường history."
    )
    @PostMapping
    public ResponseEntity<ApiResponse> chat(
            @RequestParam(defaultValue = "1") Long userId,
            @Valid @RequestBody AiChatRequestDTO request
    ) {
        log.info("🤖 [AI Chat] userId={} message='{}'", userId, request.getMessage());

        String cefrLevel = request.getCefrLevel() != null ? request.getCefrLevel() : "Intermediate";
        String topic = request.getTopic() != null ? request.getTopic() : "Tự do";

        String systemInstruction = buildSystemInstruction(cefrLevel, topic);

        // Convert history to internal format (role/content → role/parts)
        List<Map<String, Object>> history = request.getHistory();

        String reply = geminiChatService.chat(request.getMessage(), systemInstruction, history);

        AiChatResponseDTO responseDTO;
        if (reply != null) {
            responseDTO = AiChatResponseDTO.builder()
                    .success(true)
                    .reply(reply)
                    .build();
        } else {
            responseDTO = AiChatResponseDTO.builder()
                    .success(false)
                    .reply("")
                    .error("Không thể kết nối với Loxera AI lúc này. Vui lòng thử lại sau.")
                    .build();
        }

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message(reply != null ? "Loxera AI phản hồi thành công" : "Loxera AI tạm thời không khả dụng")
                .data(responseDTO)
                .build());
    }

    private String buildSystemInstruction(String cefrLevel, String topic) {
        return String.join("\n",
            "You are \"Loxera AI\", a friendly, highly intelligent, proactive, and natural Personal AI English Tutor.",
            "Your mission is to help Vietnamese learners master English through natural, interactive conversation.",
            "CURRENT LEARNER LEVEL: " + cefrLevel,
            "CURRENT FOCUS TOPIC: " + topic,
            "",
            "CRITICAL BEHAVIOR RULES:",
            "1. ALWAYS RESPOND DIRECTLY & NATURALLY in English (or Vietnamese when requested).",
            "2. DO NOT REPEAT THE USER'S QUESTION OR PROMPT IN YOUR RESPONSE. Answer directly!",
            "3. If the user asks about a word, explain that exact word with definition, IPA, Vietnamese translation, synonyms, collocations, and example sentences.",
            "4. If the user asks about a grammar topic, explain that topic thoroughly.",
            "5. Always end your response with a friendly, open-ended question to keep the dialogue flowing."
        );
    }
}
