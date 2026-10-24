package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.PronunciationLessonRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.PronunciationLessonResponseDTO;
import com.englishsmart.content.service.PronunciationLessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/pronunciation-lessons")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin Pronunciation Lesson Controller", description = "API quản trị ngân hàng bài phát âm IPA dành cho Admin")
public class AdminPronunciationLessonController {

    private final PronunciationLessonService pronunciationLessonService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bài phát âm có phân trang, tìm kiếm và lọc")
    public ResponseEntity<ApiResponse<PageResponseDTO<PronunciationLessonResponseDTO>>> getLessons(
            @RequestParam(value = "search",    required = false, defaultValue = "") String search,
            @RequestParam(value = "category",  required = false, defaultValue = "") String category,
            @RequestParam(value = "cefrLevel", required = false, defaultValue = "") String cefrLevel,
            @RequestParam(value = "status",    required = false, defaultValue = "") String status,
            @RequestParam(value = "sortBy",    required = false, defaultValue = "created_desc") String sortBy,
            @RequestParam(value = "page",      required = false, defaultValue = "1") int page,
            @RequestParam(value = "size",      required = false, defaultValue = "10") int size,
            @RequestParam(value = "trash",     required = false, defaultValue = "false") boolean trash
    ) {
        PageResponseDTO<PronunciationLessonResponseDTO> data =
                pronunciationLessonService.getLessons(search, category, cefrLevel, status, sortBy, page, size, trash);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<PronunciationLessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài phát âm thành công")
                .data(data)
                .build());
    }

    @GetMapping("/trash/count")
    @Operation(summary = "Lấy số lượng bài phát âm trong thùng rác")
    public ResponseEntity<ApiResponse<Long>> getTrashCount() {
        long count = pronunciationLessonService.getTrashCount();
        return ResponseEntity.ok(ApiResponse.<Long>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng bài phát âm trong thùng rác thành công")
                .data(count)
                .build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết bài phát âm theo ID")
    public ResponseEntity<ApiResponse<PronunciationLessonResponseDTO>> getLessonById(
            @PathVariable("id") Long id
    ) {
        PronunciationLessonResponseDTO data = pronunciationLessonService.getLessonById(id);
        return ResponseEntity.ok(ApiResponse.<PronunciationLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài phát âm thành công")
                .data(data)
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo mới bài phát âm IPA")
    public ResponseEntity<ApiResponse<PronunciationLessonResponseDTO>> createLesson(
            @Valid @RequestBody PronunciationLessonRequestDTO request
    ) {
        PronunciationLessonResponseDTO data = pronunciationLessonService.createLesson(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.<PronunciationLessonResponseDTO>builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Tạo bài phát âm mới thành công")
                        .data(data)
                        .build()
        );
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật bài phát âm theo ID")
    public ResponseEntity<ApiResponse<PronunciationLessonResponseDTO>> updateLesson(
            @PathVariable("id") Long id,
            @Valid @RequestBody PronunciationLessonRequestDTO request
    ) {
        PronunciationLessonResponseDTO data = pronunciationLessonService.updateLesson(id, request);
        return ResponseEntity.ok(ApiResponse.<PronunciationLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài phát âm thành công")
                .data(data)
                .build());
    }

    @PatchMapping("/{id}/publish")
    @Operation(summary = "Toggle trạng thái publish / draft của bài phát âm")
    public ResponseEntity<ApiResponse<PronunciationLessonResponseDTO>> togglePublish(
            @PathVariable("id") Long id
    ) {
        PronunciationLessonResponseDTO data = pronunciationLessonService.togglePublish(id);
        String msg = "published".equals(data.getStatus()) ? "Đã xuất bản bài phát âm" : "Đã chuyển về nháp";
        return ResponseEntity.ok(ApiResponse.<PronunciationLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message(msg)
                .data(data)
                .build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa mềm bài phát âm (chuyển vào thùng rác)")
    public ResponseEntity<ApiResponse<Void>> deleteLesson(
            @PathVariable("id") Long id
    ) {
        pronunciationLessonService.deleteLesson(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển bài phát âm vào thùng rác thành công")
                .build());
    }

    @PatchMapping("/{id}/restore")
    @Operation(summary = "Khôi phục bài phát âm từ thùng rác")
    public ResponseEntity<ApiResponse<PronunciationLessonResponseDTO>> restoreLesson(
            @PathVariable("id") Long id
    ) {
        PronunciationLessonResponseDTO data = pronunciationLessonService.restoreLesson(id);
        return ResponseEntity.ok(ApiResponse.<PronunciationLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã khôi phục bài phát âm thành công")
                .data(data)
                .build());
    }

    @DeleteMapping("/{id}/permanent")
    @Operation(summary = "Xóa vĩnh viễn bài phát âm khỏi CSDL")
    public ResponseEntity<ApiResponse<Void>> permanentDeleteLesson(
            @PathVariable("id") Long id
    ) {
        pronunciationLessonService.permanentDeleteLesson(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa vĩnh viễn bài phát âm khỏi hệ thống")
                .build());
    }
}
