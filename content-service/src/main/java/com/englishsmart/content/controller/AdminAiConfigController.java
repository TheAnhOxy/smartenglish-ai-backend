package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.AiKeyConfigRequest;
import com.englishsmart.content.dto.request.AiSystemConfigRequest;
import com.englishsmart.content.dto.response.AiKeyConfigDTO;
import com.englishsmart.content.dto.response.AiSystemConfigDTO;
import com.englishsmart.content.dto.response.AiTestConnectionResponse;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.security.AiChatIdentityService;
import com.englishsmart.content.service.AiProviderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/admin/ai")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin AI Configuration Controller", description = "Quản lý Nhà cung cấp AI (Gemini, Groq, OpenRouter, OpenAI), Khóa kết nối API và Định mức sử dụng")
public class AdminAiConfigController {

    private final AiProviderService aiProviderService;
    private final AiChatIdentityService identityService;

    @GetMapping("/config")
    @Operation(summary = "Lấy toàn bộ cấu hình AI hệ thống hiện tại")
    public ResponseEntity<ApiResponse<AiSystemConfigDTO>> getConfig(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        identityService.requireAdmin(authorization);
        AiSystemConfigDTO config = aiProviderService.getConfig();
        return ResponseEntity.ok(ApiResponse.<AiSystemConfigDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Tải cấu hình AI hệ thống thành công")
                .data(config)
                .build());
    }

    @PutMapping("/config")
    @Operation(summary = "Cập nhật thông số AI hệ thống (nhà cung cấp chính, mô hình, mức độ sáng tạo)")
    public ResponseEntity<ApiResponse<AiSystemConfigDTO>> updateConfig(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody AiSystemConfigRequest request
    ) {
        identityService.requireAdmin(authorization);
        AiSystemConfigDTO updated = aiProviderService.updateConfig(request);
        return ResponseEntity.ok(ApiResponse.<AiSystemConfigDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật cấu hình AI thành công")
                .data(updated)
                .build());
    }

    @PostMapping("/keys")
    @Operation(summary = "Thêm mới hoặc cập nhật khóa kết nối AI (Groq, OpenRouter, Gemini, OpenAI)")
    public ResponseEntity<ApiResponse<AiKeyConfigDTO>> addOrUpdateKey(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody AiKeyConfigRequest request
    ) {
        identityService.requireAdmin(authorization);
        AiKeyConfigDTO saved = aiProviderService.addOrUpdateKey(request);
        return ResponseEntity.ok(ApiResponse.<AiKeyConfigDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lưu khóa kết nối AI thành công")
                .data(saved)
                .build());
    }

    @DeleteMapping("/keys/{id}")
    @Operation(summary = "Xóa khóa kết nối AI")
    public ResponseEntity<ApiResponse<Void>> deleteKey(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") String id
    ) {
        identityService.requireAdmin(authorization);
        aiProviderService.deleteKey(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa khóa kết nối AI")
                .build());
    }

    @PostMapping("/keys/{id}/activate")
    @Operation(summary = "Kích hoạt khóa làm nhà cung cấp và mô hình chính")
    public ResponseEntity<ApiResponse<AiKeyConfigDTO>> activateKey(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") String id
    ) {
        identityService.requireAdmin(authorization);
        AiKeyConfigDTO activated = aiProviderService.activateKey(id);
        return ResponseEntity.ok(ApiResponse.<AiKeyConfigDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã kích hoạt khóa làm nhà cung cấp chính")
                .data(activated)
                .build());
    }

    @PostMapping("/test-connection")
    @Operation(summary = "Kiểm tra kết nối và đo độ trễ tới nhà cung cấp AI")
    public ResponseEntity<ApiResponse<AiTestConnectionResponse>> testConnection(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) Map<String, String> body
    ) {
        identityService.requireAdmin(authorization);
        String provider = body != null ? body.get("provider") : null;
        String apiKey = body != null ? body.get("apiKey") : null;
        String model = body != null ? body.get("model") : null;

        AiTestConnectionResponse res = aiProviderService.testConnection(provider, apiKey, model);
        return ResponseEntity.ok(ApiResponse.<AiTestConnectionResponse>builder()
                .status(HttpStatus.OK.value())
                .message(res.getMessage())
                .data(res)
                .build());
    }
}
