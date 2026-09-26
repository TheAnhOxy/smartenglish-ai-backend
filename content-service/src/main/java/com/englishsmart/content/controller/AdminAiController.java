package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.service.GeminiAiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/ai")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*", allowedHeaders = "*")
@Tag(name = "Admin AI Assistant Controller", description = "Các API phục vụ AI Chatbot (Teacher Cáo), Sinh học liệu AI Studio và Tạo khung khóa học")
public class AdminAiController {

    private final GeminiAiService geminiAiService;

    @PostMapping("/chat")
    @Operation(summary = "Chat với Trợ lý AI Teacher Cáo (Hỗ trợ phân quyền Admin vs Teacher)")
    public ResponseEntity<ApiResponse<Map<String, String>>> chat(
            @RequestBody Map<String, Object> request
    ) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) request.get("messages");
        String userRole = (String) request.getOrDefault("userRole", "admin");

        log.info("🤖 [Admin AI Chat] Role='{}', số tin nhắn={}", userRole, messages != null ? messages.size() : 0);
        String reply = geminiAiService.chat(messages, userRole);

        return ResponseEntity.ok(ApiResponse.<Map<String, String>>builder()
                .status(HttpStatus.OK.value())
                .message("Trợ lý Teacher Cáo phản hồi thành công")
                .data(Map.of("reply", reply))
                .build());
    }

    @PostMapping("/generate-content")
    @Operation(summary = "Sinh nội dung học liệu tự động (Reading, Quiz, TOEIC Part 5/6, Cloze)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> generateContent(
            @RequestBody Map<String, Object> request
    ) {
        String type = (String) request.getOrDefault("type", "reading");
        String topic = (String) request.getOrDefault("topic", "General English");
        String level = (String) request.getOrDefault("level", "B2");
        Object qCountObj = request.get("questionCount");
        int questionCount = 3;
        if (qCountObj instanceof Number) {
            questionCount = ((Number) qCountObj).intValue();
        } else if (qCountObj != null) {
            try {
                questionCount = Integer.parseInt(qCountObj.toString());
            } catch (Exception ignored) {}
        }

        log.info("✨ [Admin AI Content] Sinh học liệu: type='{}', topic='{}', level='{}', questions={}",
                type, topic, level, questionCount);

        Map<String, Object> content = geminiAiService.generateContent(type, topic, level, questionCount);

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Sinh nội dung học liệu thành công")
                .data(content)
                .build());
    }

    @PostMapping("/generate-curriculum")
    @Operation(summary = "Sinh khung chương trình khóa học và các bài học leo tháp bằng AI")
    public ResponseEntity<ApiResponse<Map<String, Object>>> generateCurriculum(
            @RequestBody Map<String, Object> request
    ) {
        String topic = (String) request.getOrDefault("topic", "General English");
        String level = (String) request.getOrDefault("level", "B1");
        String courseType = (String) request.getOrDefault("courseType", "STRUCTURED");

        log.info("✨ [Admin AI Curriculum] Sinh khung khóa học: topic='{}', level='{}', courseType='{}'",
                topic, level, courseType);

        Map<String, Object> curriculum = geminiAiService.generateCurriculum(topic, level, courseType);

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Sinh khung khóa học thành công")
                .data(curriculum)
                .build());
    }
}
