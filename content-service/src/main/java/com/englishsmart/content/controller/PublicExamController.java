package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.PublicExamFilterDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.PublicExamDetailResponseDTO;
import com.englishsmart.content.dto.response.PublicExamSummaryResponseDTO;
import com.englishsmart.content.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/content/exams")
@RequiredArgsConstructor
@Validated
@Tag(name = "Public Exam Controller", description = "API bài thi đã xuất bản dành cho học viên")
public class PublicExamController {

    private final ExamService examService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bài thi đã xuất bản")
    public ResponseEntity<ApiResponse<PageResponseDTO<PublicExamSummaryResponseDTO>>> getPublishedExams(
            @Valid @ModelAttribute PublicExamFilterDTO filter
    ) {
        PageResponseDTO<PublicExamSummaryResponseDTO> data = examService.getPublicExams(filter);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<PublicExamSummaryResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài thi thành công")
                .data(data)
                .build());
    }

    @GetMapping("/categories")
    @Operation(summary = "Lấy các thể loại bài thi đang được xuất bản")
    public ResponseEntity<ApiResponse<List<String>>> getPublishedCategories() {
        List<String> data = examService.getPublicCategories();
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách thể loại bài thi thành công")
                .data(data)
                .build());
    }

    @GetMapping("/{id:[0-9]+}")
    @Operation(summary = "Lấy thông tin trước khi bắt đầu một bài thi đã xuất bản")
    public ResponseEntity<ApiResponse<PublicExamDetailResponseDTO>> getPublishedExamById(
            @PathVariable("id") Long id
    ) {
        PublicExamDetailResponseDTO data = examService.getPublicExamById(id);
        return ResponseEntity.ok(ApiResponse.<PublicExamDetailResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài thi thành công")
                .data(data)
                .build());
    }
}
