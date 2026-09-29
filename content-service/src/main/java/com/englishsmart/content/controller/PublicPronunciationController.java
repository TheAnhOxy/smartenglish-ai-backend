package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.PronunciationLessonResponseDTO;
import com.englishsmart.content.service.PronunciationLessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Public endpoint for mobile/student app to fetch pronunciation lessons (published only).
 */
@RestController
@RequestMapping("/content/pronunciation-lessons")
@RequiredArgsConstructor
@Tag(name = "Public Pronunciation Lesson", description = "API công khai danh sách bài phát âm cho học viên mobile")
public class PublicPronunciationController {

    private final PronunciationLessonService pronunciationLessonService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bài phát âm đã publish cho học viên (mobile)")
    public ResponseEntity<ApiResponse<PageResponseDTO<PronunciationLessonResponseDTO>>> getPublishedLessons(
            @RequestParam(value = "search",    required = false, defaultValue = "") String search,
            @RequestParam(value = "category",  required = false, defaultValue = "") String category,
            @RequestParam(value = "cefrLevel", required = false, defaultValue = "") String cefrLevel,
            @RequestParam(value = "page",      required = false, defaultValue = "0") int page,
            @RequestParam(value = "size",      required = false, defaultValue = "20") int size
    ) {
        // Chỉ lấy bài đã published
        PageResponseDTO<PronunciationLessonResponseDTO> data =
                pronunciationLessonService.getLessons(search, category, cefrLevel, "published", "created_desc", page + 1, size);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<PronunciationLessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài phát âm thành công")
                .data(data)
                .build());
    }
}
