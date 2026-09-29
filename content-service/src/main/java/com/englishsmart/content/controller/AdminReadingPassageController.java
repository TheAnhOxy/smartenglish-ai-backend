package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.ReadingPassageFilterDTO;
import com.englishsmart.content.dto.request.ReadingPassageRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;
import com.englishsmart.content.service.ReadingPassageService;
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
@RequestMapping("/admin/reading-passages")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Reading Controller", description = "APIs Quản trị viên quản lý kho bài luyện đọc hiểu (Reading Passages)")
public class AdminReadingPassageController {

    private final ReadingPassageService readingPassageService;

    // ─── List & Filter ────────────────────────────────────────────────────────

    @Operation(summary = "Lấy danh sách bài đọc hiểu có phân trang và bộ lọc")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponseDTO<ReadingPassageResponseDTO>>> getPassages(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String cefrLevel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "created_desc") String sortBy,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "8") int size,
            @RequestParam(required = false, defaultValue = "false") boolean trash
    ) {
        ReadingPassageFilterDTO filter = ReadingPassageFilterDTO.builder()
                .search(search)
                .topic(topic)
                .cefrLevel(cefrLevel)
                .status(status)
                .sortBy(sortBy)
                .page(page)
                .size(size)
                .trash(trash)
                .build();

        PageResponseDTO<ReadingPassageResponseDTO> result = readingPassageService.getPassages(filter);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<ReadingPassageResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài đọc hiểu thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Lấy chi tiết một bài đọc hiểu theo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> getPassageById(@PathVariable Long id) {
        ReadingPassageResponseDTO passage = readingPassageService.getPassageById(id);
        return ResponseEntity.ok(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài đọc thành công")
                .data(passage)
                .build());
    }

    @Operation(summary = "Lấy danh sách chủ đề bài đọc hiểu (distinct)")
    @GetMapping("/topics")
    public ResponseEntity<ApiResponse<List<String>>> getTopics() {
        List<String> topics = readingPassageService.getTopics();
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách chủ đề thành công")
                .data(topics)
                .build());
    }

    @Operation(summary = "Lấy số lượng bài đọc trong thùng rác")
    @GetMapping("/trash/count")
    public ResponseEntity<ApiResponse<Long>> getTrashCount() {
        long count = readingPassageService.getTrashCount();
        return ResponseEntity.ok(ApiResponse.<Long>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng thùng rác thành công")
                .data(count)
                .build());
    }

    // ─── Create / Update ──────────────────────────────────────────────────────

    @Operation(summary = "Tạo bài đọc hiểu mới")
    @PostMapping
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> createPassage(
            @Valid @RequestBody ReadingPassageRequestDTO request) {
        ReadingPassageResponseDTO created = readingPassageService.createPassage(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bài đọc hiểu mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật bài đọc hiểu theo ID")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> updatePassage(
            @PathVariable Long id,
            @Valid @RequestBody ReadingPassageRequestDTO request) {
        ReadingPassageResponseDTO updated = readingPassageService.updatePassage(id, request);
        return ResponseEntity.ok(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài đọc hiểu thành công")
                .data(updated)
                .build());
    }

    // ─── Actions ──────────────────────────────────────────────────────────────

    @Operation(summary = "Toggle trạng thái Published/Draft của bài đọc")
    @PatchMapping("/{id}/publish")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> togglePublish(@PathVariable Long id) {
        ReadingPassageResponseDTO updated = readingPassageService.togglePublish(id);
        return ResponseEntity.ok(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã đổi trạng thái bài đọc hiểu thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Nhân bản bài đọc hiểu (tạo bản sao Draft)")
    @PostMapping("/{id}/duplicate")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> duplicatePassage(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> authorInfo) {
        String authorName  = authorInfo != null ? authorInfo.get("authorName")  : null;
        String authorEmail = authorInfo != null ? authorInfo.get("authorEmail") : null;
        ReadingPassageResponseDTO duplicated = readingPassageService.duplicatePassage(id, authorName, authorEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã nhân bản bài đọc hiểu thành công")
                .data(duplicated)
                .build());
    }

    // ─── Delete / Restore ─────────────────────────────────────────────────────

    @Operation(summary = "Xóa mềm bài đọc (chuyển vào thùng rác)")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePassage(@PathVariable Long id) {
        readingPassageService.deletePassage(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển bài đọc hiểu vào thùng rác thành công")
                .build());
    }

    @Operation(summary = "Khôi phục bài đọc hiểu từ thùng rác")
    @PatchMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> restorePassage(@PathVariable Long id) {
        ReadingPassageResponseDTO restored = readingPassageService.restorePassage(id);
        return ResponseEntity.ok(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã khôi phục bài đọc hiểu thành công")
                .data(restored)
                .build());
    }

    @Operation(summary = "Xóa vĩnh viễn bài đọc khỏi cơ sở dữ liệu")
    @DeleteMapping("/{id}/permanent")
    public ResponseEntity<ApiResponse<Void>> permanentDeletePassage(@PathVariable Long id) {
        readingPassageService.permanentDeletePassage(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa vĩnh viễn bài đọc hiểu khỏi hệ thống")
                .build());
    }
}
