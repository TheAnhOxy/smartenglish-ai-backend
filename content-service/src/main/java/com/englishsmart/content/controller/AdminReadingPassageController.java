package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.ReadingPassageRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;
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
@RequestMapping("/admin/reading-passages")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Reading Controller", description = "APIs Quản trị viên quản lý kho bài luyện đọc (Reading Passages)")
public class AdminReadingPassageController {

    private final ReadingListeningService readingListeningService;

    @Operation(summary = "Lấy danh sách các bài luyện đọc")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ReadingPassageResponseDTO>>> getReadingPassages(
            @RequestParam(required = false) String cefrLevel,
            @RequestParam(required = false) Long topicId
    ) {
        List<ReadingPassageResponseDTO> passages = readingListeningService.getReadingPassages(cefrLevel, topicId);
        return ResponseEntity.ok(ApiResponse.<List<ReadingPassageResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài đọc thành công")
                .data(passages)
                .build());
    }

    @Operation(summary = "Lấy chi tiết một bài luyện đọc")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> getReadingPassageById(@PathVariable("id") Long id) {
        ReadingPassageResponseDTO passage = readingListeningService.getReadingPassageDetail(id);
        return ResponseEntity.ok(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài đọc thành công")
                .data(passage)
                .build());
    }

    @Operation(summary = "Tạo bài luyện đọc mới")
    @PostMapping
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> createReadingPassage(@jakarta.validation.Valid @RequestBody ReadingPassageRequestDTO request) {
        ReadingPassageResponseDTO created = readingListeningService.createReadingPassage(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bài luyện đọc mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật bài luyện đọc theo ID")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> updateReadingPassage(
            @PathVariable("id") Long id,
            @jakarta.validation.Valid @RequestBody ReadingPassageRequestDTO request
    ) {
        ReadingPassageResponseDTO updated = readingListeningService.updateReadingPassage(id, request);
        return ResponseEntity.ok(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài luyện đọc thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa bài luyện đọc theo ID")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteReadingPassage(@PathVariable("id") Long id) {
        readingListeningService.deleteReadingPassage(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Xóa bài luyện đọc thành công")
                .build());
    }
}
