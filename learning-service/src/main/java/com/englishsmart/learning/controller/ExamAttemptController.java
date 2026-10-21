package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.SaveAnswerRequestDTO;
import com.englishsmart.learning.dto.request.SubmitExamAttemptRequest;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.ExamAttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.ExamAttemptSessionResponseDTO;
import com.englishsmart.learning.service.ExamAttemptService;
import com.englishsmart.learning.security.JwtIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/learning/exams")
@RequiredArgsConstructor
@Tag(name = "Exam Attempts Controller", description = "APIs Học viên làm bài thi TOEIC/Placement và lưu kết quả vào learning-service")
public class ExamAttemptController {

    private final ExamAttemptService examAttemptService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Bắt đầu lượt làm bài thi mới hoặc khôi phục phiên đang làm")
    @PostMapping("/{examId}/start")
    public ResponseEntity<ApiResponse> startAttempt(
            @PathVariable("examId") Long examId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        ExamAttemptSessionResponseDTO session = examAttemptService.startAttempt(userId, examId);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Bắt đầu bài thi thành công")
                        .data(session)
                        .build()
        );
    }

    @Operation(summary = "Lấy phiên làm bài thi đang diễn ra")
    @GetMapping("/{examId}/active")
    public ResponseEntity<ApiResponse> getActiveAttempt(
            @PathVariable("examId") Long examId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        ExamAttemptSessionResponseDTO session = examAttemptService.getActiveAttempt(userId, examId);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy phiên làm bài thi đang diễn ra thành công")
                        .data(session)
                        .build()
        );
    }

    @Operation(summary = "Nộp bài thi và chấm điểm")
    @PostMapping("/attempts/{attemptId}/submit")
    public ResponseEntity<ApiResponse> submitAttempt(
            @PathVariable("attemptId") Long attemptId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SubmitExamAttemptRequest request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        ExamAttemptResultResponseDTO result = examAttemptService.submitAttempt(userId, attemptId, request);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Nộp bài thi thành công")
                        .data(result)
                        .build()
        );
    }

    @Operation(summary = "Xem kết quả bài thi theo ID lượt thi")
    @GetMapping("/attempts/{attemptId}")
    public ResponseEntity<ApiResponse> getAttemptResult(
            @PathVariable("attemptId") Long attemptId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
        ExamAttemptResultResponseDTO result = examAttemptService.getAttemptResult(userId, attemptId);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy kết quả bài thi thành công")
                        .data(result)
                        .build()
        );
    }

    @Operation(summary = "Lịch sử tất cả các lượt làm bài thi của học viên")
    @GetMapping("/history")
    public ResponseEntity<ApiResponse> getAllUserAttempts(
            @RequestParam(required = false) Long examId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Long userId = identityService.requireUser(authorization).id();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        Page<ExamAttemptResultResponseDTO> history = examAttemptService.getUserAttempts(userId, examId, pageable);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy lịch sử làm bài thi thành công")
                        .data(history)
                        .build()
        );
    }

    @Operation(summary = "Lịch sử các lượt làm bài thi của học viên")
    @GetMapping("/{examId}/history")
    public ResponseEntity<ApiResponse> getAttemptHistory(
            @PathVariable("examId") Long examId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Long userId = identityService.requireUser(authorization).id();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        Page<ExamAttemptResultResponseDTO> history = examAttemptService.getUserAttempts(userId, examId, pageable);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Lấy lịch sử làm bài thi thành công")
                        .data(history)
                        .build()
        );
    }

    @Operation(summary = "Admin xem lịch sử các lượt làm bài thi của học viên theo targetUserId")
    @GetMapping("/admin/users/{targetUserId}/history")
    public ResponseEntity<ApiResponse> getAdminUserAttempts(
            @PathVariable("targetUserId") Long targetUserId,
            @RequestParam(required = false) Long examId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        identityService.requireAdmin(authorization);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        Page<ExamAttemptResultResponseDTO> history = examAttemptService.getUserAttempts(targetUserId, examId, pageable);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Admin lấy lịch sử làm bài thi của học viên thành công")
                        .data(history)
                        .build()
        );
    }

    @Operation(summary = "Lưu đáp án từng câu trong khi làm bài (real-time save)")
    @PutMapping("/attempts/{attemptId}/answers")
    public ResponseEntity<Void> saveAnswer(
            @PathVariable("attemptId") Long attemptId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SaveAnswerRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        examAttemptService.saveAnswer(
                userId,
                attemptId,
                request.getQuestionId(),
                request.getSelectedAnswer(),
                request.getBookmarked()
        );
        return ResponseEntity.noContent().build();
    }
}
