package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.GrammarLessonFilterDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.GrammarLessonResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.service.GrammarLessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/content/grammar-lessons")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Public Grammar Lesson Controller", description = "API lấy danh sách bài học ngữ pháp dành cho học viên (Mobile/Web)")
public class PublicGrammarController {

    private final GrammarLessonService grammarLessonService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bài học ngữ pháp đã xuất bản dành cho học viên")
    public ResponseEntity<ApiResponse<PageResponseDTO<GrammarLessonResponseDTO>>> getPublicLessons(
            @Valid @ModelAttribute GrammarLessonFilterDTO filter
    ) {
        if (filter == null) {
            filter = new GrammarLessonFilterDTO();
        }
        filter.setStatus("published");
        filter.setTrash(false);
        PageResponseDTO<GrammarLessonResponseDTO> data = grammarLessonService.getLessons(filter);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<GrammarLessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài học ngữ pháp thành công")
                .data(data)
                .build());
    }

    @GetMapping("/topics")
    @Operation(summary = "Lấy danh sách các chủ điểm ngữ pháp")
    public ResponseEntity<ApiResponse<List<String>>> getTopics() {
        List<String> topics = grammarLessonService.getTopics();
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách chủ điểm thành công")
                .data(topics)
                .build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết bài học ngữ pháp theo ID")
    public ResponseEntity<ApiResponse<GrammarLessonResponseDTO>> getPublicLessonById(
            @PathVariable("id") Long id
    ) {
        GrammarLessonResponseDTO data = grammarLessonService.getLessonById(id);
        return ResponseEntity.ok(ApiResponse.<GrammarLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài học ngữ pháp thành công")
                .data(data)
                .build());
    }
}
