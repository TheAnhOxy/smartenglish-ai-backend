package com.englishsmart.aipractice.controller;

import com.englishsmart.aipractice.dto.request.PronunciationEvaluateRequestDTO;
import com.englishsmart.aipractice.dto.request.RoleplayChatRequestDTO;
import com.englishsmart.aipractice.dto.response.ApiResponse;
import com.englishsmart.aipractice.dto.response.PronunciationResultResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayChatResponseDTO;
import com.englishsmart.aipractice.dto.response.RoleplayScenarioResponseDTO;
import com.englishsmart.aipractice.service.SpeakingPracticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai-practice/speaking")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Speaking & AI Roleplay Practice", description = "APIs nhận dạng giọng nói, chấm điểm phát âm chi tiết và luyện hội thoại đóng vai với AI")
public class SpeakingPracticeController {

    private final SpeakingPracticeService speakingPracticeService;

    @Operation(summary = "Ghi âm, nhận dạng và chấm điểm phát âm giọng nói chi tiết (Accuracy, Stress, Intonation, Fluency)")
    @PostMapping("/pronunciation/evaluate")
    public ResponseEntity<ApiResponse> evaluatePronunciation(
            @RequestParam(defaultValue = "1") Long userId,
            @Valid @RequestBody PronunciationEvaluateRequestDTO request
    ) {
        PronunciationResultResponseDTO result = speakingPracticeService.evaluatePronunciation(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Chấm điểm kết quả phát âm thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Lấy danh sách các kịch bản luyện hội thoại AI Roleplay")
    @GetMapping("/roleplay/scenarios")
    public ResponseEntity<ApiResponse> getRoleplayScenarios(@RequestParam(value = "cefrLevel", required = false) String cefrLevel) {
        List<RoleplayScenarioResponseDTO> scenarios = speakingPracticeService.getRoleplayScenarios(cefrLevel);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách kịch bản AI Roleplay thành công")
                .data(scenarios)
                .build());
    }

    @Operation(summary = "Luyện thoại hội thoại đóng vai với AI theo lượt (AI Roleplay Dialogue)")
    @PostMapping("/roleplay/chat")
    public ResponseEntity<ApiResponse> chatRoleplayTurn(
            @RequestParam(defaultValue = "1") Long userId,
            @Valid @RequestBody RoleplayChatRequestDTO request
    ) {
        RoleplayChatResponseDTO response = speakingPracticeService.chatRoleplayTurn(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Phản hồi hội thoại AI Roleplay thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Lấy hạn mức lượt chat luyện nói AI hôm nay (20 lượt/ngày cho Free)")
    @GetMapping("/roleplay/quota")
    public ResponseEntity<ApiResponse> getRoleplayQuota(
            @RequestParam(defaultValue = "1") Long userId,
            @RequestParam(defaultValue = "false") Boolean isPremium
    ) {
        var quota = speakingPracticeService.getRoleplayQuota(userId, isPremium);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin hạn mức luyện nói thành công")
                .data(quota)
                .build());
    }
}

