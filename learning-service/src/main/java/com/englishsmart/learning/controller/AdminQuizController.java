package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.AdminQuestionRequestDTO;
import com.englishsmart.learning.dto.request.AdminQuizRequestDTO;
import com.englishsmart.learning.dto.response.AdminQuestionResponseDTO;
import com.englishsmart.learning.dto.response.AdminQuizResponseDTO;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.enums.QuizType;
import com.englishsmart.learning.service.AdminQuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/admin/quizzes")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Quiz Controller", description = "APIs Quản trị viên quản lý toàn bộ bài kiểm tra và ngân hàng câu hỏi")
public class AdminQuizController {

    private final AdminQuizService adminQuizService;

    @Operation(summary = "Lấy danh sách tất cả các bài kiểm tra / Quiz")
    @GetMapping
    public ResponseEntity<ApiResponse> getAllQuizzes(
            @RequestParam(required = false) QuizType quizType,
            @RequestParam(required = false) Boolean isTemplate,
            @RequestParam(required = false) String tag
    ) {
        List<AdminQuizResponseDTO> quizzes = adminQuizService.getAllQuizzes(quizType, isTemplate, tag);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài kiểm tra thành công")
                .data(quizzes)
                .build());
    }

    @Operation(summary = "Lấy chi tiết một bài kiểm tra kèm danh sách câu hỏi")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getQuizById(@PathVariable("id") Long id) {
        AdminQuizResponseDTO quiz = adminQuizService.getQuizById(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài kiểm tra thành công")
                .data(quiz)
                .build());
    }

    @Operation(summary = "Tạo bài kiểm tra mới")
    @PostMapping
    public ResponseEntity<ApiResponse> createQuiz(@RequestBody AdminQuizRequestDTO request) {
        AdminQuizResponseDTO created = adminQuizService.createQuiz(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bài kiểm tra mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật bài kiểm tra")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateQuiz(
            @PathVariable("id") Long id,
            @RequestBody AdminQuizRequestDTO request
    ) {
        AdminQuizResponseDTO updated = adminQuizService.updateQuiz(id, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài kiểm tra thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa bài kiểm tra")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteQuiz(@PathVariable("id") Long id) {
        adminQuizService.deleteQuiz(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa bài kiểm tra thành công")
                .build());
    }

    @Operation(summary = "Thêm câu hỏi vào bài kiểm tra")
    @PostMapping("/{id}/questions")
    public ResponseEntity<ApiResponse> addQuestionToQuiz(
            @PathVariable("id") Long id,
            @RequestBody AdminQuestionRequestDTO request
    ) {
        AdminQuestionResponseDTO question = adminQuizService.addQuestion(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Thêm câu hỏi thành công")
                .data(question)
                .build());
    }

    @Operation(summary = "Cập nhật câu hỏi trong bài kiểm tra")
    @PutMapping("/{id}/questions/{qId}")
    public ResponseEntity<ApiResponse> updateQuestion(
            @PathVariable("id") Long id,
            @PathVariable("qId") Long qId,
            @RequestBody AdminQuestionRequestDTO request
    ) {
        AdminQuestionResponseDTO updated = adminQuizService.updateQuestion(id, qId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật câu hỏi thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa câu hỏi khỏi bài kiểm tra")
    @DeleteMapping("/{id}/questions/{qId}")
    public ResponseEntity<ApiResponse> deleteQuestion(
            @PathVariable("id") Long id,
            @PathVariable("qId") Long qId
    ) {
        adminQuizService.deleteQuestion(id, qId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa câu hỏi thành công")
                .build());
    }
}
