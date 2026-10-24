package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.StudentAssessmentResponseDTO;
import com.englishsmart.learning.dto.response.StudentProgressResponseDTO;
import com.englishsmart.learning.service.StudentAnalyticsService;
import com.englishsmart.learning.service.StudentAssessmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/learning/analytics")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Student Analytics & AI Assessment", description = "APIs Thống kê tiến độ thực tế, Audit học lực và Phân tích điểm yếu AI")
public class StudentAnalyticsController {

    private final StudentAnalyticsService studentAnalyticsService;
    private final StudentAssessmentService studentAssessmentService;

    @Operation(summary = "Thống kê tiến độ học tập thực tế", description = "Lấy dữ liệu thời gian học theo tuần, chuỗi streak, từ vựng SRS, độ chính xác quiz và biểu đồ 5 kỹ năng")
    @GetMapping("/progress")
    public ResponseEntity<ApiResponse> getStudentProgress(
            @RequestParam(required = false) Long userId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId
    ) {
        Long effectiveUserId = userId != null ? userId : (headerUserId != null ? headerUserId : 1L);
        StudentProgressResponseDTO progress = studentAnalyticsService.getStudentProgress(effectiveUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thống kê tiến độ học viên thành công")
                .data(progress)
                .build());
    }

    @Operation(summary = "Audit học lực & Phân tích điểm yếu AI kèm bài tập củng cố", description = "Audit toàn bộ lịch sử bài học, từ vựng hay quên (lapses), các câu hỏi trắc nghiệm làm sai và gọi AI phân tích điểm yếu cùng bài tập khắc phục")
    @GetMapping("/assessment")
    public ResponseEntity<ApiResponse> getStudentAssessment(
            @RequestParam(required = false) Long userId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId
    ) {
        Long effectiveUserId = userId != null ? userId : (headerUserId != null ? headerUserId : 1L);
        StudentAssessmentResponseDTO assessment = studentAssessmentService.getStudentAssessment(effectiveUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy kết quả đánh giá học lực AI thành công")
                .data(assessment)
                .build());
    }
}
