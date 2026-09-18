package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.ListeningLessonRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.service.ReadingListeningService;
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
@RequestMapping("/admin/listening-lessons")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Listening Controller", description = "APIs Quản trị viên quản lý kho bài luyện nghe (Listening Lessons)")
public class AdminListeningLessonController {

    private final ReadingListeningService readingListeningService;

    @Operation(summary = "Lấy danh sách các bài luyện nghe")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ListeningLessonResponseDTO>>> getListeningLessons(
            @RequestParam(required = false) String cefrLevel,
            @RequestParam(required = false) Long topicId
    ) {
        List<ListeningLessonResponseDTO> lessons = readingListeningService.getListeningLessons(cefrLevel, topicId);
        return ResponseEntity.ok(ApiResponse.<List<ListeningLessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài nghe thành công")
                .data(lessons)
                .build());
    }

    @Operation(summary = "Lấy chi tiết một bài luyện nghe")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> getListeningLessonById(@PathVariable("id") Long id) {
        ListeningLessonResponseDTO lesson = readingListeningService.getListeningLessonDetail(id);
        return ResponseEntity.ok(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài nghe thành công")
                .data(lesson)
                .build());
    }

    @Operation(summary = "Tạo bài luyện nghe mới")
    @PostMapping
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> createListeningLesson(@jakarta.validation.Valid @RequestBody ListeningLessonRequestDTO request) {
        ListeningLessonResponseDTO created = readingListeningService.createListeningLesson(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bài luyện nghe mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật bài luyện nghe theo ID")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> updateListeningLesson(
            @PathVariable("id") Long id,
            @jakarta.validation.Valid @RequestBody ListeningLessonRequestDTO request
    ) {
        ListeningLessonResponseDTO updated = readingListeningService.updateListeningLesson(id, request);
        return ResponseEntity.ok(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài luyện nghe thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa bài luyện nghe theo ID")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteListeningLesson(@PathVariable("id") Long id) {
        readingListeningService.deleteListeningLesson(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Xóa bài luyện nghe thành công")
                .build());
    }
}
