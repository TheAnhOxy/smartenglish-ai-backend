package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.ExamFilterDTO;
import com.englishsmart.content.dto.request.ExamRequestDTO;
import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.ExamResponseDTO;
import com.englishsmart.content.dto.response.ExamValidationResponseDTO;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.service.ExamService;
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
@RequestMapping("/admin/exams")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Exam & Quiz Controller", description = "APIs Quản trị viên quản lý ngân hàng Đề thi & Bài kiểm tra (TOEIC Full/Mini, Placement Test, Quiz)")
public class AdminExamController {

    private final ExamService examService;

    // ─── List & Filter ────────────────────────────────────────────────────────

    @Operation(summary = "Lấy danh sách bài thi / kiểm tra có phân trang và bộ lọc")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponseDTO<ExamResponseDTO>>> getExams(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String cefrLevel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "created_desc") String sortBy,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "8") int size,
            @RequestParam(required = false, defaultValue = "false") boolean trash
    ) {
        ExamFilterDTO filter = ExamFilterDTO.builder()
                .search(search)
                .category(category)
                .cefrLevel(cefrLevel)
                .status(status)
                .sortBy(sortBy)
                .page(page)
                .size(size)
                .trash(trash)
                .build();

        PageResponseDTO<ExamResponseDTO> result = examService.getExams(filter);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<ExamResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài thi thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Lấy danh sách thể loại đề thi (distinct)")
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<String>>> getCategories() {
        List<String> categories = examService.getCategories();
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách thể loại bài thi thành công")
                .data(categories)
                .build());
    }

    @Operation(summary = "Lấy số lượng bài thi trong thùng rác")
    @GetMapping("/trash/count")
    public ResponseEntity<ApiResponse<Long>> getTrashCount() {
        long count = examService.getTrashCount();
        return ResponseEntity.ok(ApiResponse.<Long>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng thùng rác thành công")
                .data(count)
                .build());
    }

    @Operation(summary = "Lấy danh sách bài thi trong thùng rác")
    @GetMapping("/trash")
    public ResponseEntity<ApiResponse<PageResponseDTO<ExamResponseDTO>>> getTrashExams(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String cefrLevel,
            @RequestParam(required = false, defaultValue = "created_desc") String sortBy,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "8") int size
    ) {
        ExamFilterDTO filter = ExamFilterDTO.builder()
                .search(search)
                .category(category)
                .cefrLevel(cefrLevel)
                .sortBy(sortBy)
                .page(page)
                .size(size)
                .trash(true)
                .build();

        PageResponseDTO<ExamResponseDTO> result = examService.getExams(filter);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<ExamResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách thùng rác thành công")
                .data(result)
                .build());
    }

    @Operation(summary = "Lấy chi tiết một bài thi theo ID")
    @GetMapping("/{id:[0-9]+}")
    public ResponseEntity<ApiResponse<ExamResponseDTO>> getExamById(@PathVariable Long id) {
        ExamResponseDTO exam = examService.getExamById(id);
        return ResponseEntity.ok(ApiResponse.<ExamResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài thi thành công")
                .data(exam)
                .build());
    }

    // ─── Create / Update ──────────────────────────────────────────────────────

    @Operation(summary = "Kiểm tra đề trước khi nhập: chuẩn hoá câu hỏi, báo lỗi cấu trúc TOEIC và đề trùng")
    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<ExamValidationResponseDTO>> validateExam(
            @RequestBody ExamRequestDTO request,
            @RequestParam(required = false) Long excludeId
    ) {
        return ResponseEntity.ok(ApiResponse.<ExamValidationResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Đã kiểm tra đề")
                .data(examService.validateExam(request, excludeId))
                .build());
    }

    @Operation(summary = "Tạo bài thi / bài kiểm tra mới")
    @PostMapping
    public ResponseEntity<ApiResponse<ExamResponseDTO>> createExam(@Valid @RequestBody ExamRequestDTO request) {
        ExamResponseDTO created = examService.createExam(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ExamResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bài thi mới thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Cập nhật bài thi theo ID")
    @PutMapping("/{id:[0-9]+}")
    public ResponseEntity<ApiResponse<ExamResponseDTO>> updateExam(
            @PathVariable Long id,
            @Valid @RequestBody ExamRequestDTO request
    ) {
        ExamResponseDTO updated = examService.updateExam(id, request);
        return ResponseEntity.ok(ApiResponse.<ExamResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bài thi thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Đổi trạng thái xuất bản (published <-> draft)")
    @PatchMapping("/{id:[0-9]+}/publish")
    public ResponseEntity<ApiResponse<ExamResponseDTO>> togglePublish(@PathVariable Long id) {
        ExamResponseDTO updated = examService.togglePublish(id);
        return ResponseEntity.ok(ApiResponse.<ExamResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Thay đổi trạng thái xuất bản thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Nhân bản một bài thi thành bản nháp mới")
    @PostMapping("/{id:[0-9]+}/duplicate")
    public ResponseEntity<ApiResponse<ExamResponseDTO>> duplicateExam(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> authorInfo
    ) {
        String authorName  = (authorInfo != null) ? authorInfo.get("authorName")  : null;
        String authorEmail = (authorInfo != null) ? authorInfo.get("authorEmail") : null;

        ExamResponseDTO duplicated = examService.duplicateExam(id, authorName, authorEmail);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ExamResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Nhân bản bài thi thành công")
                .data(duplicated)
                .build());
    }

    // ─── Trash / Delete Operations ────────────────────────────────────────────

    @Operation(summary = "Chuyển bài thi vào thùng rác (xóa mềm)")
    @DeleteMapping("/{id:[0-9]+}")
    public ResponseEntity<ApiResponse<Void>> deleteExam(@PathVariable Long id) {
        examService.deleteExam(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển bài thi vào thùng rác")
                .build());
    }

    @Operation(summary = "Khôi phục bài thi từ thùng rác")
    @PatchMapping("/{id:[0-9]+}/restore")
    public ResponseEntity<ApiResponse<Void>> restoreExam(@PathVariable Long id) {
        examService.restoreExam(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Khôi phục bài thi thành công")
                .build());
    }

    @Operation(summary = "Xóa vĩnh viễn bài thi khỏi cơ sở dữ liệu")
    @DeleteMapping("/{id:[0-9]+}/permanent")
    public ResponseEntity<ApiResponse<Void>> permanentDeleteExam(@PathVariable Long id) {
        examService.permanentDeleteExam(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa vĩnh viễn bài thi")
                .build());
    }
}
