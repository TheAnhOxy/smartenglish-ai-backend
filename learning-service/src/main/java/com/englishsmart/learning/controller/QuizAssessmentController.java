package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.SubmitAttemptRequestDTO;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.AttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.QuizResponseDTO;
import com.englishsmart.learning.service.QuizAssessmentService;
import com.englishsmart.learning.security.JwtIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/learning")
@RequiredArgsConstructor
@Tag(name = "Quiz & Exams", description = "APIs Kiểm tra, Quiz ngữ pháp, Thi thử TOEIC và IELTS")
public class QuizAssessmentController {

    private final QuizAssessmentService quizAssessmentService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Danh sách bài thi / quiz kiểm tra", description = "Lọc bài thi theo loại (VOCABULARY_QUIZ, GRAMMAR_TEST, TOEIC_MOCK, IELTS_MOCK, AI_GENERATED) hoặc kỹ năng")
    @GetMapping("/quizzes")
    public ResponseEntity<ApiResponse> getQuizzes(
            @RequestParam(required = false) String quizType,
            @RequestParam(required = false) String skillTag
    ) {
        List<QuizResponseDTO> quizzes = quizAssessmentService.getQuizzes(quizType, skillTag);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài kiểm tra thành công")
                .data(quizzes)
                .build());
    }

    @Operation(summary = "Xem chi tiết đề thi và các câu hỏi")
    @GetMapping("/quizzes/{id}")
    public ResponseEntity<ApiResponse> getQuizDetail(@PathVariable("id") Long quizId) {
        QuizResponseDTO quiz = quizAssessmentService.getQuizDetail(quizId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài kiểm tra thành công")
                .data(quiz)
                .build());
    }

    @Operation(summary = "Bắt đầu làm bài thi / quiz", description = "Tạo lượt thi mới (Attempt) và lưu thời gian bắt đầu")
    @PostMapping("/quizzes/{id}/start")
    public ResponseEntity<ApiResponse> startAttempt(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long quizId
    ) {
        Long userId = identityService.requireUser(authorization).id();
        AttemptResultResponseDTO attempt = quizAssessmentService.startAttempt(userId, quizId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Bắt đầu bài thi thành công")
                .data(attempt)
                .build());
    }

    @Operation(summary = "Nộp bài thi / quiz", description = "Nộp danh sách câu trả lời, tính điểm phần trăm, thống kê kỹ năng và giải thích chi tiết đáp án")
    @PostMapping("/attempts/submit")
    public ResponseEntity<ApiResponse> submitAttempt(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SubmitAttemptRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        AttemptResultResponseDTO result = quizAssessmentService.submitAttempt(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Nộp bài thi thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Xem kết quả bài thi chi tiết", description = "Lấy thông tin lượt thi đã thực hiện kèm danh sách câu trả lời và đáp án đúng")
    @GetMapping("/attempts/{id}")
    public ResponseEntity<ApiResponse> getAttemptResult(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long attemptId
    ) {
        Long userId = identityService.requireUser(authorization).id();
        AttemptResultResponseDTO result = quizAssessmentService.getAttemptResult(userId, attemptId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy kết quả lượt thi thành công")
                .data(result)
                .build());
    }
}
