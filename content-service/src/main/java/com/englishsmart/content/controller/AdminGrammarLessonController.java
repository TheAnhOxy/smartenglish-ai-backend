package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.GrammarLessonFilterDTO;
import com.englishsmart.content.dto.request.GrammarLessonRequestDTO;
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
import java.util.Map;

@RestController
@RequestMapping("/admin/grammar-lessons")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin Grammar Lesson Controller", description = "API quản trị ngân hàng bài học Ngữ pháp dành cho Admin")
public class AdminGrammarLessonController {

    private final GrammarLessonService grammarLessonService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bài học ngữ pháp có phân trang, tìm kiếm và lọc qua DTO")
    public ResponseEntity<ApiResponse<PageResponseDTO<GrammarLessonResponseDTO>>> getLessons(
            @Valid @ModelAttribute GrammarLessonFilterDTO filter
    ) {
        PageResponseDTO<GrammarLessonResponseDTO> data = grammarLessonService.getLessons(filter);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<GrammarLessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài học ngữ pháp thành công")
                .data(data)
                .build());
    }

    @GetMapping("/trash/count")
    @Operation(summary = "Lấy số lượng bài học ngữ pháp đang nằm trong thùng rác")
    public ResponseEntity<ApiResponse<Long>> getTrashCount() {
        long count = grammarLessonService.getTrashCount();
        return ResponseEntity.ok(ApiResponse.<Long>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng bài học trong thùng rác thành công")
                .data(count)
                .build());
    }

    @GetMapping("/topics")
    @Operation(summary = "Lấy danh sách các chủ điểm ngữ pháp có trong hệ thống")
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
    public ResponseEntity<ApiResponse<GrammarLessonResponseDTO>> getLessonById(
            @PathVariable("id") Long id
    ) {
        GrammarLessonResponseDTO data = grammarLessonService.getLessonById(id);
        return ResponseEntity.ok(ApiResponse.<GrammarLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài học ngữ pháp thành công")
                .data(data)
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo mới bài học ngữ pháp")
    public ResponseEntity<ApiResponse<GrammarLessonResponseDTO>> createLesson(
            @Valid @RequestBody GrammarLessonRequestDTO request
    ) {
        GrammarLessonResponseDTO data = grammarLessonService.createLesson(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.<GrammarLessonResponseDTO>builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Tạo bài học ngữ pháp mới thành công")
                        .data(data)
                        .build()
        );
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật bài học ngữ pháp theo ID")
    public ResponseEntity<ApiResponse<GrammarLessonResponseDTO>> updateLesson(
            @PathVariable("id") Long id,
            @Valid @RequestBody GrammarLessonRequestDTO request
    ) {
        GrammarLessonResponseDTO data = grammarLessonService.updateLesson(id, request);
        return ResponseEntity.ok(ApiResponse.<GrammarLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài học ngữ pháp thành công")
                .data(data)
                .build());
    }

    @PatchMapping("/{id}/publish")
    @Operation(summary = "Toggle trạng thái publish / draft của bài học ngữ pháp")
    public ResponseEntity<ApiResponse<GrammarLessonResponseDTO>> togglePublish(
            @PathVariable("id") Long id
    ) {
        GrammarLessonResponseDTO data = grammarLessonService.togglePublish(id);
        String msg = "published".equals(data.getStatus()) ? "Đã xuất bản bài học ngữ pháp" : "Đã chuyển về bản nháp";
        return ResponseEntity.ok(ApiResponse.<GrammarLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message(msg)
                .data(data)
                .build());
    }

    @PostMapping("/{id}/duplicate")
    @Operation(summary = "Nhân bản bài học ngữ pháp thành bản nháp mới")
    public ResponseEntity<ApiResponse<GrammarLessonResponseDTO>> duplicateLesson(
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, String> authorInfo
    ) {
        String authorName = authorInfo != null ? authorInfo.get("authorName") : null;
        String authorEmail = authorInfo != null ? authorInfo.get("authorEmail") : null;
        GrammarLessonResponseDTO data = grammarLessonService.duplicateLesson(id, authorName, authorEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.<GrammarLessonResponseDTO>builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Nhân bản bài học ngữ pháp thành công")
                        .data(data)
                        .build()
        );
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa mềm bài học ngữ pháp (chuyển vào thùng rác)")
    public ResponseEntity<ApiResponse<Void>> deleteLesson(
            @PathVariable("id") Long id
    ) {
        grammarLessonService.deleteLesson(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển bài học ngữ pháp vào thùng rác")
                .build());
    }

    @PatchMapping("/{id}/restore")
    @Operation(summary = "Khôi phục bài học ngữ pháp từ thùng rác")
    public ResponseEntity<ApiResponse<GrammarLessonResponseDTO>> restoreLesson(
            @PathVariable("id") Long id
    ) {
        GrammarLessonResponseDTO data = grammarLessonService.restoreLesson(id);
        return ResponseEntity.ok(ApiResponse.<GrammarLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Khôi phục bài học ngữ pháp thành công")
                .data(data)
                .build());
    }

    @DeleteMapping("/{id}/permanent")
    @Operation(summary = "Xóa vĩnh viễn bài học ngữ pháp khỏi cơ sở dữ liệu")
    public ResponseEntity<ApiResponse<Void>> permanentDeleteLesson(
            @PathVariable("id") Long id
    ) {
        grammarLessonService.permanentDeleteLesson(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa vĩnh viễn bài học ngữ pháp")
                .build());
    }
}
