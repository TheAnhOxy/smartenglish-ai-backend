package com.englishsmart.aipractice.controller;

import com.englishsmart.aipractice.dto.request.AiGenerateScenarioRequestDTO;
import com.englishsmart.aipractice.dto.request.RoleplayScenarioRequestDTO;
import com.englishsmart.aipractice.dto.response.ApiResponse;
import com.englishsmart.aipractice.dto.response.RoleplayScenarioResponseDTO;
import com.englishsmart.aipractice.service.SpeakingPracticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping({"/ai-practice/admin/scenarios", "/admin/speaking/scenarios"})
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Speaking Scenario Controller", description = "APIs Quản trị viên quản lý kịch bản luyện nói và đàm thoại AI Roleplay")
public class AdminSpeakingScenarioController {

    private final SpeakingPracticeService speakingPracticeService;

    @Operation(summary = "Lấy danh sách kịch bản luyện nói có phân trang, lọc theo level, category và từ khóa")
    @GetMapping
    public ResponseEntity<ApiResponse> getScenarios(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "cefrLevel", required = false) String cefrLevel,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "search", required = false) String search
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Page<RoleplayScenarioResponseDTO> result = speakingPracticeService.getAdminScenarios(cefrLevel, category, search, pageable);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách kịch bản luyện nói thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Lấy thông tin chi tiết một kịch bản luyện nói")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getScenarioById(@PathVariable("id") Long id) {
        RoleplayScenarioResponseDTO scenario = speakingPracticeService.getScenarioById(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết kịch bản thành công")
                .data(scenario)
                .build());
    }

    @Operation(summary = "Tạo mới kịch bản luyện nói / đàm thoại AI Roleplay")
    @PostMapping
    public ResponseEntity<ApiResponse> createScenario(@Valid @RequestBody RoleplayScenarioRequestDTO request) {
        RoleplayScenarioResponseDTO created = speakingPracticeService.createScenario(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo kịch bản luyện nói thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật kịch bản luyện nói")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateScenario(
            @PathVariable("id") Long id,
            @Valid @RequestBody RoleplayScenarioRequestDTO request
    ) {
        RoleplayScenarioResponseDTO updated = speakingPracticeService.updateScenario(id, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật kịch bản thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa kịch bản luyện nói")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteScenario(@PathVariable("id") Long id) {
        speakingPracticeService.deleteScenario(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa kịch bản thành công")
                .data(true)
                .build());
    }

    @Operation(summary = "Trợ lý AI Gemini tự động sinh kịch bản hội thoại đầy đủ theo chủ đề")
    @PostMapping("/generate-ai")
    public ResponseEntity<ApiResponse> generateScenarioWithAi(@Valid @RequestBody AiGenerateScenarioRequestDTO request) {
        Map<String, Object> generated = speakingPracticeService.generateScenarioWithAi(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Trợ lý AI đã tạo kịch bản thành công")
                .data(generated)
                .build());
    }
}
