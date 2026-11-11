package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.service.impl.TranslationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Dịch nhanh đoạn văn bản người dùng bôi đen (mobile học viên và web quản trị). Gateway yêu cầu đăng nhập. */
@RestController
@RequestMapping("/content")
@RequiredArgsConstructor
@Tag(name = "Translation", description = "Dịch nhanh từ/cụm từ sang tiếng Việt")
public class TranslationController {

    private final TranslationService translationService;

    @Operation(summary = "Dịch từ hoặc cụm từ được bôi đen sang tiếng Việt")
    @PostMapping("/translate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> translate(@RequestBody Map<String, Object> body) {
        Object text = body != null ? body.get("text") : null;
        Map<String, Object> result = translationService.translate(text != null ? text.toString() : "");
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Dịch thành công")
                .data(result)
                .build());
    }
}
