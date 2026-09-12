package com.englishsmart.content.controller;

import com.englishsmart.content.dto.response.ApiResponse;
import com.englishsmart.content.dto.response.PageResponseDTO;
import com.englishsmart.content.dto.response.TopicExploreResponseDTO;
import com.englishsmart.content.dto.response.WordDetailResponseDTO;
import com.englishsmart.content.service.PublicVocabularyService;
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
@Tag(name = "Public Vocabulary Exploration", description = "APIs tra cứu từ vựng, khám phá kho từ vựng theo chủ đề và trình độ CEFR")
public class PublicVocabularyController {

    private final PublicVocabularyService publicVocabularyService;

    @Operation(summary = "Tra cứu chi tiết từ vựng theo từ (Lookup Word)")
    @GetMapping("/words/lookup")
    public ResponseEntity<ApiResponse<WordDetailResponseDTO>> lookupWord(@RequestParam("word") String word) {
        WordDetailResponseDTO detail = publicVocabularyService.lookupWord(word);
        return ResponseEntity.ok(ApiResponse.<WordDetailResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Tra cứu từ vựng thành công")
                .data(detail)
                .build());
    }

    @Operation(summary = "Xem chi tiết từ vựng theo ID")
    @GetMapping("/words/{id}")
    public ResponseEntity<ApiResponse<WordDetailResponseDTO>> getWordById(@PathVariable("id") Long id) {
        WordDetailResponseDTO detail = publicVocabularyService.getWordById(id);
        return ResponseEntity.ok(ApiResponse.<WordDetailResponseDTO>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin từ vựng thành công")
                .data(detail)
                .build());
    }

    @Operation(summary = "Tìm kiếm từ vựng (phân trang, từ loại, chủ đề, trình độ)")
    @GetMapping("/words/search")
    public ResponseEntity<ApiResponse<PageResponseDTO<WordDetailResponseDTO>>> searchWords(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "partOfSpeech", required = false) String partOfSpeech,
            @RequestParam(value = "topicId", required = false) Long topicId,
            @RequestParam(value = "cefrLevel", required = false) String cefrLevel,
            @RequestParam(value = "page", required = false, defaultValue = "1") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size
    ) {
        PageResponseDTO<WordDetailResponseDTO> response = publicVocabularyService.searchWords(search, partOfSpeech, topicId, cefrLevel, page, size);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<WordDetailResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Tìm kiếm từ vựng thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Khám phá kho từ vựng theo chủ đề và trình độ CEFR")
    @GetMapping("/words/explore")
    public ResponseEntity<ApiResponse<PageResponseDTO<WordDetailResponseDTO>>> exploreWords(
            @RequestParam(value = "topicId", required = false) Long topicId,
            @RequestParam(value = "cefrLevel", required = false) String cefrLevel,
            @RequestParam(value = "page", required = false, defaultValue = "1") int page,
            @RequestParam(value = "size", required = false, defaultValue = "10") int size
    ) {
        PageResponseDTO<WordDetailResponseDTO> response = publicVocabularyService.exploreWords(topicId, cefrLevel, page, size);
        return ResponseEntity.ok(ApiResponse.<PageResponseDTO<WordDetailResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Khám phá từ vựng thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Lấy danh sách các chủ đề từ vựng")
    @GetMapping("/topics")
    public ResponseEntity<ApiResponse<List<TopicExploreResponseDTO>>> getTopics() {
        List<TopicExploreResponseDTO> topics = publicVocabularyService.getTopics();
        return ResponseEntity.ok(ApiResponse.<List<TopicExploreResponseDTO>>builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách chủ đề thành công")
                .data(topics)
                .build());
    }
}
