package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.request.AiChatMessageRequest;
import com.englishsmart.content.dto.response.AiChatConversationDTO;
import com.englishsmart.content.dto.response.AiChatMessageDTO;
import com.englishsmart.content.dto.response.AiChatPageDTO;
import com.englishsmart.content.dto.response.AiChatQuotaDTO;
import com.englishsmart.content.dto.response.AiChatReplyDTO;
import com.englishsmart.content.security.AiChatIdentity;
import com.englishsmart.content.security.AiChatIdentityService;
import com.englishsmart.content.service.AiChatConversationService;
import com.englishsmart.content.service.GeminiAiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/ai")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin AI Assistant Controller", description = "Các API phục vụ AI Chatbot (Teacher Cáo), Sinh học liệu AI Studio và Tạo khung khóa học")
public class AdminAiController {

    private final GeminiAiService geminiAiService;
    private final AiChatIdentityService identityService;
    private final AiChatConversationService conversationService;

    @PostMapping("/chat")
    @Operation(summary = "Chat với Trợ lý AI Teacher Cáo (Hỗ trợ phân quyền Admin vs Teacher)")
    public ResponseEntity<ApiResponse<Map<String, String>>> chat(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> request
    ) {
        AiChatIdentity identity = identityService.requireIdentity(authorization);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) request.get("messages");
        if (messages == null || messages.isEmpty() || messages.size() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lịch sử chat phải có từ 1 đến 20 tin nhắn");
        }
        for (Map<String, Object> message : messages) {
            boundedString(message, "content", "", 1, 4000);
        }

        log.info("🤖 [Admin AI Chat] userId={}, role='{}', số tin nhắn={}", identity.userId(), identity.role(), messages != null ? messages.size() : 0);
        String reply = geminiAiService.chat(messages, identity.role());

        return ResponseEntity.ok(ApiResponse.<Map<String, String>>builder()
                .status(HttpStatus.OK.value())
                .message("Trợ lý Teacher Cáo phản hồi thành công")
                .data(Map.of("reply", reply))
                .build());
    }

    @PostMapping("/conversations")
    @Operation(summary = "Tạo cuộc trò chuyện Teacher Cáo mới")
    public ResponseEntity<ApiResponse<AiChatConversationDTO>> createConversation(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        AiChatIdentity identity = identityService.requireIdentity(authorization);
        AiChatConversationDTO data = conversationService.createConversation(identity);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                HttpStatus.CREATED.value(), "Tạo cuộc trò chuyện thành công", data));
    }

    @GetMapping("/conversations")
    @Operation(summary = "Lấy lịch sử cuộc trò chuyện có phân trang")
    public ResponseEntity<ApiResponse<AiChatPageDTO<AiChatConversationDTO>>> getConversations(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        AiChatIdentity identity = identityService.requireIdentity(authorization);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK.value(), "Lấy lịch sử hội thoại thành công",
                conversationService.listConversations(identity, Math.max(0, page), Math.min(100, Math.max(1, size)))));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "Lấy tin nhắn trong một cuộc trò chuyện có phân trang")
    public ResponseEntity<ApiResponse<AiChatPageDTO<AiChatMessageDTO>>> getConversationMessages(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        AiChatIdentity identity = identityService.requireIdentity(authorization);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK.value(), "Lấy tin nhắn thành công",
                conversationService.listMessages(identity, conversationId, Math.max(0, page), Math.min(100, Math.max(1, size)))));
    }

    @PostMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "Gửi tin nhắn và lưu phản hồi Teacher Cáo")
    public ResponseEntity<ApiResponse<AiChatReplyDTO>> sendConversationMessage(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long conversationId,
            @Valid @RequestBody AiChatMessageRequest request) {
        AiChatIdentity identity = identityService.requireIdentity(authorization);
        AiChatReplyDTO data = conversationService.sendMessage(identity, conversationId, request.getContent());
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK.value(), "Teacher Cáo phản hồi thành công", data));
    }

    @DeleteMapping("/conversations/{conversationId}")
    @Operation(summary = "Lưu trữ một cuộc trò chuyện")
    public ResponseEntity<ApiResponse<Void>> archiveConversation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long conversationId) {
        AiChatIdentity identity = identityService.requireIdentity(authorization);
        conversationService.archiveConversation(identity, conversationId);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK.value(), "Đã lưu trữ cuộc trò chuyện"));
    }

    @GetMapping("/quota")
    @Operation(summary = "Lấy hạn mức Teacher Cáo trong ngày")
    public ResponseEntity<ApiResponse<AiChatQuotaDTO>> getChatQuota(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        AiChatIdentity identity = identityService.requireIdentity(authorization);
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK.value(), "Lấy hạn mức AI Chat thành công",
                conversationService.getQuota(identity)));
    }

    @PostMapping("/generate-content")
    @Operation(summary = "Sinh nội dung học liệu tự động (Reading, Quiz, TOEIC Part 5/6, Cloze)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> generateContent(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @RequestBody Map<String, Object> request
    ) {
        identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        String type = boundedString(request, "type", "reading", 1, 32);
        String topic = boundedString(request, "topic", "General English", 1, 500);
        String level = boundedString(request, "level", "B2", 1, 16);
        Object qCountObj = request.get("questionCount");
        int questionCount = 3;
        if (qCountObj instanceof Number) {
            questionCount = ((Number) qCountObj).intValue();
        } else if (qCountObj != null) {
            try {
                questionCount = Integer.parseInt(qCountObj.toString());
            } catch (Exception ignored) {}
        }
        questionCount = Math.min(50, Math.max(1, questionCount));

        String instructions = boundedString(request, "instructions", "", 0, 1000);

        log.info("[Admin AI Content] Sinh học liệu: type='{}', topic='{}', level='{}', questions={}, hasInstructions={}",
                type, topic, level, questionCount, !instructions.isEmpty());

        Map<String, Object> content = geminiAiService.generateContent(type, topic, level, questionCount, instructions);

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Sinh nội dung học liệu thành công")
                .data(content)
                .build());
    }

    @PostMapping("/generate-curriculum")
    @Operation(summary = "Sinh khung chương trình khóa học và các bài học leo tháp bằng AI")
    public ResponseEntity<ApiResponse<Map<String, Object>>> generateCurriculum(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Gateway-User-Id", required = false) String gatewayUserId,
            @RequestHeader(value = "X-Gateway-User-Role", required = false) String gatewayUserRole,
            @RequestBody Map<String, Object> request
    ) {
        identityService.requireAdminOrTeacher(authorization, gatewayUserId, gatewayUserRole);
        String topic = boundedString(request, "topic", "General English", 1, 500);
        String level = boundedString(request, "level", "B1", 1, 16);
        String courseType = boundedString(request, "courseType", "STRUCTURED", 1, 32);

        log.info("✨ [Admin AI Curriculum] Sinh khung khóa học: topic='{}', level='{}', courseType='{}'",
                topic, level, courseType);

        Map<String, Object> curriculum = geminiAiService.generateCurriculum(topic, level, courseType);

        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Sinh khung khóa học thành công")
                .data(curriculum)
                .build());
    }

    private String boundedString(Map<String, Object> request, String key, String defaultValue, int min, int max) {
        Object raw = request.get(key);
        String value = raw == null ? defaultValue : String.valueOf(raw).trim();
        if (value.length() < min || value.length() > max) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    key + " phải có độ dài từ " + min + " đến " + max + " ký tự");
        }
        return value;
    }
}
