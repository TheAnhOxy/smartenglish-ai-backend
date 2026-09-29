package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.ListeningLessonFilterDTO;
import com.englishsmart.content.dto.request.ListeningLessonRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.service.ListeningLessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/admin/listening-lessons")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Listening Controller", description = "APIs Quản trị viên quản lý kho bài luyện nghe (Listening Lessons)")
public class AdminListeningLessonController {

    private final ListeningLessonService listeningLessonService;

    @Operation(summary = "Lấy danh sách các bài luyện nghe có phân trang và bộ lọc")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponseDTO<ListeningLessonResponseDTO>>> getListeningLessons(
            @Valid @ModelAttribute ListeningLessonFilterDTO filter
    ) {
        PageResponseDTO<ListeningLessonResponseDTO> data = listeningLessonService.getLessons(filter);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<ListeningLessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài nghe thành công")
                .data(data)
                .build());
    }

    @Operation(summary = "Lấy số liệu thống kê bài luyện nghe")
    @GetMapping("/statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatistics() {
        Map<String, Object> stats = listeningLessonService.getStatistics();
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thống kê bài nghe thành công")
                .data(stats)
                .build());
    }

    @Operation(summary = "Lấy danh sách các chủ đề bài nghe")
    @GetMapping("/topics")
    public ResponseEntity<ApiResponse<List<String>>> getTopics() {
        List<String> topics = listeningLessonService.getTopics();
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách chủ đề thành công")
                .data(topics)
                .build());
    }

    @Operation(summary = "Lấy danh sách các phân loại bài nghe (Part 1-4, hội thoại, podcast...)")
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<String>>> getCategories() {
        List<String> categories = listeningLessonService.getCategories();
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách phân loại thành công")
                .data(categories)
                .build());
    }

    @Operation(summary = "Lấy chi tiết một bài luyện nghe")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> getListeningLessonById(@PathVariable("id") Long id) {
        ListeningLessonResponseDTO lesson = listeningLessonService.getLessonById(id);
        return ResponseEntity.ok(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài nghe thành công")
                .data(lesson)
                .build());
    }

    @Operation(summary = "Tạo bài luyện nghe mới")
    @PostMapping
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> createListeningLesson(
            @Valid @RequestBody ListeningLessonRequestDTO request,
            @RequestHeader(value = "X-User-Name", required = false) String authorName,
            @RequestHeader(value = "X-User-Email", required = false) String authorEmail
    ) {
        ListeningLessonResponseDTO created = listeningLessonService.createLesson(request, authorName, authorEmail);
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
            @Valid @RequestBody ListeningLessonRequestDTO request
    ) {
        ListeningLessonResponseDTO updated = listeningLessonService.updateLesson(id, request);
        return ResponseEntity.ok(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài luyện nghe thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Chuyển đổi trạng thái xuất bản / bản nháp")
    @PatchMapping("/{id}/publish")
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> togglePublish(@PathVariable("id") Long id) {
        ListeningLessonResponseDTO updated = listeningLessonService.togglePublish(id);
        return ResponseEntity.ok(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đổi trạng thái xuất bản thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Nhân bản bài luyện nghe")
    @PostMapping("/{id}/duplicate")
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> duplicateLesson(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-User-Name", required = false) String authorName,
            @RequestHeader(value = "X-User-Email", required = false) String authorEmail
    ) {
        ListeningLessonResponseDTO cloned = listeningLessonService.duplicateLesson(id, authorName, authorEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Nhân bản bài luyện nghe thành công")
                .data(cloned)
                .build());
    }

    @Operation(summary = "Xóa mềm bài luyện nghe (chuyển vào thùng rác)")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteListeningLesson(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-User-Name", required = false) String deletedBy
    ) {
        listeningLessonService.deleteLesson(id, deletedBy);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển bài luyện nghe vào thùng rác")
                .build());
    }

    @Operation(summary = "Khôi phục bài luyện nghe từ thùng rác")
    @PatchMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> restoreLesson(@PathVariable("id") Long id) {
        ListeningLessonResponseDTO restored = listeningLessonService.restoreLesson(id);
        return ResponseEntity.ok(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Khôi phục bài luyện nghe thành công")
                .data(restored)
                .build());
    }

    @Operation(summary = "Xóa vĩnh viễn bài luyện nghe")
    @DeleteMapping("/{id}/permanent")
    public ResponseEntity<ApiResponse<Void>> permanentDeleteLesson(@PathVariable("id") Long id) {
        listeningLessonService.permanentDeleteLesson(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa vĩnh viễn bài luyện nghe khỏi hệ thống")
                .build());
    }
}
