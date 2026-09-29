package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.ListeningLessonResponseDTO;
import com.englishsmart.content.dto.response.ReadingPassageResponseDTO;
import com.englishsmart.content.service.ListeningLessonService;
import com.englishsmart.content.service.ReadingListeningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/content")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Reading & Listening Skills", description = "APIs Luyện đọc và Luyện nghe tiếng Anh theo trình độ CEFR và chủ đề")
public class ReadingListeningController {

    private final ReadingListeningService readingListeningService;
    private final ListeningLessonService listeningLessonService;

    @Operation(summary = "Danh sách các bài luyện đọc (Reading Passages)", description = "Lọc bài đọc theo trình độ CEFR (A1-C2) và chủ đề")
    @GetMapping("/reading/passages")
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

    @Operation(summary = "Chi tiết bài luyện đọc", description = "Bao gồm đoạn văn bài đọc, tra cứu từ vựng quan trọng và danh sách câu hỏi kiểm tra sau bài")
    @GetMapping("/reading/passages/{id}")
    public ResponseEntity<ApiResponse<ReadingPassageResponseDTO>> getReadingPassageDetail(@PathVariable("id") Long id) {
        ReadingPassageResponseDTO passage = readingListeningService.getReadingPassageDetail(id);
        return ResponseEntity.ok(ApiResponse.<ReadingPassageResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài đọc thành công")
                .data(passage)
                .build());
    }

    @Operation(summary = "Danh sách bài luyện nghe (Listening Lessons)", description = "Lọc bài nghe theo trình độ CEFR và chủ đề")
    @GetMapping("/listening/lessons")
    public ResponseEntity<ApiResponse<List<ListeningLessonResponseDTO>>> getListeningLessons(
            @RequestParam(required = false) String cefrLevel,
            @RequestParam(required = false) String topic
    ) {
        List<ListeningLessonResponseDTO> lessons = listeningLessonService.getPublishedLessons(cefrLevel, topic);
        return ResponseEntity.ok(ApiResponse.<List<ListeningLessonResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bài nghe thành công")
                .data(lessons)
                .build());
    }

    @Operation(summary = "Chi tiết bài luyện nghe", description = "Bao gồm Audio URL, danh sách transcript đồng bộ thời gian (Timestamp), tùy chỉnh tốc độ và câu hỏi bài tập")
    @GetMapping("/listening/lessons/{id}")
    public ResponseEntity<ApiResponse<ListeningLessonResponseDTO>> getListeningLessonDetail(@PathVariable("id") Long id) {
        ListeningLessonResponseDTO lesson = listeningLessonService.getLessonById(id);
        return ResponseEntity.ok(ApiResponse.<ListeningLessonResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bài nghe thành công")
                .data(lesson)
                .build());
    }
}
