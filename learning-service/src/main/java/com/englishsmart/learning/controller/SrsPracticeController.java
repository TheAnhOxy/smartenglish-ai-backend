package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.SrsReviewRequestDTO;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.FlashcardStudyResponseDTO;
import com.englishsmart.learning.dto.response.SrsReviewResponseDTO;
import com.englishsmart.learning.security.JwtIdentityService;
import com.englishsmart.learning.service.SrsPracticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/learning/srs")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "SRS Flashcard Practice", description = "APIs luyện tập Flashcard và đánh giá mức độ ghi nhớ (Spaced Repetition System / SM-2)")
public class SrsPracticeController {

    private final SrsPracticeService srsPracticeService;
    private final JwtIdentityService identityService;

    @Operation(summary = "Lấy danh sách các thẻ đến hạn ôn tập bằng Flashcard trong ngày")
    @GetMapping("/due-cards")
    public ResponseEntity<ApiResponse> getDueCards(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(value = "deckId", required = false) Long deckId
    ) {
        Long userId = identityService.requireUser(authorization).id();
        FlashcardStudyResponseDTO studySession = srsPracticeService.getDueCardsForStudy(userId, deckId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách thẻ cần ôn tập thành công")
                .data(studySession)
                .build());
    }

    @Operation(summary = "Hàng đợi ôn tập hôm nay: thẻ đến hạn của người học rồi đến thẻ mới (tối đa newLimit)")
    @GetMapping("/study-queue")
    public ResponseEntity<ApiResponse> getStudyQueue(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(value = "deckId", required = false) Long deckId,
            @RequestParam(value = "newLimit", defaultValue = "20") int newLimit
    ) {
        Long userId = identityService.requireUser(authorization).id();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy hàng đợi ôn tập thành công")
                .data(srsPracticeService.getStudyQueue(userId, deckId, newLimit))
                .build());
    }

    @Operation(summary = "Đánh giá mức độ ghi nhớ sau mỗi lượt ôn thẻ (0=Again, 1=Hard, 2=Good, 3=Easy)")
    @PostMapping("/review")
    public ResponseEntity<ApiResponse> submitSrsReview(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SrsReviewRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        SrsReviewResponseDTO result = srsPracticeService.submitSrsReview(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đánh giá ghi nhớ và cập nhật chu kỳ ôn tập thành công")
                .data(result)
                .build());
    }
}
