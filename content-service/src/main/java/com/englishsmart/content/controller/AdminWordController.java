package com.englishsmart.content.controller;

import com.englishsmart.content.dto.request.WordRequestDTO;
import com.englishsmart.content.dto.response.*;
import com.englishsmart.content.security.rbac.DataScope;
import com.englishsmart.content.security.rbac.RequirePermission;
import com.englishsmart.content.service.GeminiAiService;
import com.englishsmart.content.service.WordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/admin/words")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin Word Controller", description = "API quản trị kho từ vựng dành cho Admin")
public class AdminWordController {

    private final WordService wordService;
    private final GeminiAiService geminiAiService;

    @GetMapping
    @RequirePermission(value = "vocab:read_public", scope = DataScope.PUBLIC)
    @Operation(summary = "Lấy danh sách từ vựng có phân trang, tìm kiếm, lọc và sắp xếp")
    public ResponseEntity<ApiResponse<PageResponseDTO<WordResponseDTO>>> getWords(
            @RequestParam(value = "search", required = false, defaultValue = "") String search,
            @RequestParam(value = "partOfSpeech", required = false) String partOfSpeech,
            @RequestParam(value = "topicId", required = false) Long topicId,
            @RequestParam(value = "sortBy", required = false, defaultValue = "created_desc") String sortBy,
            @RequestParam(value = "trash", required = false, defaultValue = "false") boolean trash,
            @RequestParam(value = "page", required = false, defaultValue = "1") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size
    ) {
        PageResponseDTO<WordResponseDTO> response = wordService.getWords(search, partOfSpeech, topicId, sortBy, page, size, trash);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<WordResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách từ vựng thành công")
                .data(response)
                .build());
    }

    @GetMapping("/trash/count")
    @Operation(summary = "Lấy số lượng từ vựng đang nằm trong thùng rác")
    public ResponseEntity<ApiResponse<Long>> getTrashCount() {
        long count = wordService.getTrashCount();
        return ResponseEntity.ok(ApiResponse.<Long>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng từ vựng trong thùng rác thành công")
                .data(count)
                .build());
    }

    @GetMapping("/topics")
    @Operation(summary = "Lấy danh sách các chủ đề từ vựng từ CSDL")
    public ResponseEntity<ApiResponse<List<TopicResponseDTO>>> getTopics() {
        List<TopicResponseDTO> topics = wordService.getTopics();
        return ResponseEntity.ok(ApiResponse.<List<TopicResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách chủ đề thành công")
                .data(topics)
                .build());
    }

    @PostMapping("/topics/sync-counts")
    @Operation(summary = "Đồng bộ và tính toán lại word_count cho toàn bộ các chủ đề theo số từ thực tế")
    public ResponseEntity<ApiResponse<String>> syncTopicWordCounts() {
        wordService.syncTopicWordCounts();
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .status(HttpStatus.OK.value())
                .message("Đã tính toán và đồng bộ lại số lượng từ vựng cho toàn bộ chủ đề thành công")
                .data("OK")
                .build());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết từ vựng theo ID")
    public ResponseEntity<ApiResponse<WordResponseDTO>> getWordById(@PathVariable("id") Long id) {
        WordResponseDTO response = wordService.getWordById(id);
        return ResponseEntity.ok(ApiResponse.<WordResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin chi tiết từ vựng thành công")
                .data(response)
                .build());
    }

    @PostMapping
    @RequirePermission(value = "vocab:manage", scope = DataScope.ALL)
    @Operation(summary = "Thêm từ vựng mới")
    public ResponseEntity<ApiResponse<WordResponseDTO>> createWord(@jakarta.validation.Valid @RequestBody WordRequestDTO request) {
        WordResponseDTO created = wordService.createWord(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<WordResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Thêm từ vựng mới thành công")
                .data(created)
                .build());
    }

    @PutMapping("/{id}")
    @RequirePermission(value = "vocab:manage", scope = DataScope.ALL)
    @Operation(summary = "Cập nhật thông tin từ vựng theo ID")
    public ResponseEntity<ApiResponse<WordResponseDTO>> updateWord(
            @PathVariable("id") Long id,
            @jakarta.validation.Valid @RequestBody WordRequestDTO request
    ) {
        WordResponseDTO updated = wordService.updateWord(id, request);
        return ResponseEntity.ok(ApiResponse.<WordResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật từ vựng thành công")
                .data(updated)
                .build());
    }

    @PostMapping("/import")
    @RequirePermission(value = "vocab:manage", scope = DataScope.ALL)
    @Operation(summary = "Import danh sách từ vựng hàng loạt")
    public ResponseEntity<ApiResponse<List<WordResponseDTO>>> importWords(@RequestBody List<WordRequestDTO> requests) {
        List<WordResponseDTO> imported = wordService.importWords(requests);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<List<WordResponseDTO>>builder()
                .status(HttpStatus.CREATED.value())
                .message("Import danh sách từ vựng thành công (" + imported.size() + " từ)")
                .data(imported)
                .build());
    }

    @PostMapping("/check-duplicates")
    @Operation(summary = "Kiểm tra danh sách các từ vựng đã tồn tại trong CSDL")
    public ResponseEntity<ApiResponse<List<String>>> checkDuplicateWords(@RequestBody List<String> words) {
        List<String> duplicates = wordService.checkDuplicateWords(words);
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .status(HttpStatus.OK.value())
                .message("Kiểm tra từ vựng trùng lặp hoàn tất")
                .data(duplicates)
                .build());
    }

    @PostMapping(value = "/extract-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Bóc tách từ vựng từ tệp PDF bằng Gemini AI và đối soát CSDL")
    public ResponseEntity<ApiResponse<List<WordExtractDTO>>> extractPdf(
            @RequestParam("file") MultipartFile file
    ) {
        List<WordExtractDTO> extracted = geminiAiService.extractVocabularyFromPdf(file);
        return ResponseEntity.ok(ApiResponse.<List<WordExtractDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Gemini AI đã bóc tách thành công " + extracted.size() + " từ vựng từ tệp PDF")
                .data(extracted)
                .build());
    }

    @GetMapping("/auto-lookup")
    @Operation(summary = "Tra cứu nhanh từ vựng từ từ điển online & AI để tự động điền form")
    public ResponseEntity<ApiResponse<WordExtractDTO>> autoLookup(@RequestParam("word") String word) {
        WordExtractDTO result = wordService.autoLookup(word);
        return ResponseEntity.ok(ApiResponse.<WordExtractDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Tra cứu từ điển online & AI thành công")
                .data(result)
                .build());
    }

    @PostMapping("/auto-import")
    @RequirePermission(value = "vocab:manage", scope = DataScope.ALL)
    @Operation(summary = "Tra cứu và nạp ngay từ vựng vào CSDL")
    public ResponseEntity<ApiResponse<WordResponseDTO>> autoImport(@RequestParam("word") String word) {
        WordResponseDTO created = wordService.autoLookupAndSave(word);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<WordResponseDTO>builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã tra cứu và nạp thành công từ '" + word + "' vào CSDL")
                .data(created)
                .build());
    }

    @DeleteMapping("/{id}")
    @RequirePermission(value = "vocab:manage", scope = DataScope.ALL)
    @Operation(summary = "Xóa mềm từ vựng (chuyển vào thùng rác)")
    public ResponseEntity<ApiResponse<Void>> deleteWord(@PathVariable("id") Long id) {
        wordService.deleteWord(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã chuyển từ vựng vào thùng rác")
                .build());
    }

    @PatchMapping("/{id}/restore")
    @RequirePermission(value = "vocab:manage", scope = DataScope.ALL)
    @Operation(summary = "Khôi phục từ vựng từ thùng rác")
    public ResponseEntity<ApiResponse<WordResponseDTO>> restoreWord(@PathVariable("id") Long id) {
        WordResponseDTO restored = wordService.restoreWord(id);
        return ResponseEntity.ok(ApiResponse.<WordResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Khôi phục từ vựng thành công")
                .data(restored)
                .build());
    }

    @DeleteMapping("/{id}/permanent")
    @RequirePermission(value = "vocab:manage", scope = DataScope.ALL)
    @Operation(summary = "Xóa vĩnh viễn từ vựng khỏi CSDL")
    public ResponseEntity<ApiResponse<Void>> permanentDeleteWord(@PathVariable("id") Long id) {
        wordService.permanentDeleteWord(id);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa vĩnh viễn từ vựng")
                .build());
    }
}
