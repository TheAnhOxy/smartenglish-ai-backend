package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.LessonRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.LessonResponseDTO;
import com.englishsmart.content.service.LessonService;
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
@RequestMapping("/admin/lessons")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Lesson Controller", description = "APIs Quản trị viên quản lý toàn bộ bài học / unit trong khóa học")
public class AdminLessonController {

    private final LessonService lessonService;

    @Operation(summary = "Lấy danh sách bài học theo ID khóa học")
    @GetMapping
    public ResponseEntity<ApiResponse<List<LessonResponseDTO>>> getLessonsByCourse(@RequestParam("courseId") Long courseId) {
        List<LessonResponseDTO> lessons = lessonService.getLessonsByCourseId(courseId);
        return ResponseEntity.ok(ApiResponse.<List<LessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài học thành công")
                .data(lessons)
                .build());
    }

    @Operation(summary = "Lấy thông tin chi tiết một bài học")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LessonResponseDTO>> getLessonById(@PathVariable("id") Long id) {
        LessonResponseDTO lesson = lessonService.getLessonById(id);
        return ResponseEntity.ok(ApiResponse.<LessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài học thành công")
                .data(lesson)
                .build());
    }

    @Operation(summary = "Tạo bài học mới")
    @PostMapping
    public ResponseEntity<ApiResponse<LessonResponseDTO>> createLesson(@RequestBody LessonRequestDTO request) {
        LessonResponseDTO created = lessonService.createLesson(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<LessonResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bài học mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật bài học theo ID")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<LessonResponseDTO>> updateLesson(
            @PathVariable("id") Long id,
            @RequestBody LessonRequestDTO request
    ) {
        LessonResponseDTO updated = lessonService.updateLesson(id, request);
        return ResponseEntity.ok(ApiResponse.<LessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài học thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa bài học theo ID")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteLesson(@PathVariable("id") Long id) {
        lessonService.deleteLesson(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Xóa bài học thành công")
                .build());
    }
}
