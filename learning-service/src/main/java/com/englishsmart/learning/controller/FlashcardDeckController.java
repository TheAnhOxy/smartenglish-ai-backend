package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.DeckCardRequestDTO;
import com.englishsmart.learning.dto.request.DeckRequestDTO;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.DeckCardResponseDTO;
import com.englishsmart.learning.dto.response.DeckResponseDTO;
import com.englishsmart.learning.service.FlashcardDeckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/learning/decks")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Flashcard Decks", description = "APIs tạo và quản lý sổ tay / bộ thẻ từ vựng cá nhân")
public class FlashcardDeckController {

    private final FlashcardDeckService flashcardDeckService;

    @Operation(summary = "Tạo bộ thẻ từ vựng mới")
    @PostMapping
    public ResponseEntity<ApiResponse> createDeck(
            @RequestParam(defaultValue = "1") Long userId,
            @Valid @RequestBody DeckRequestDTO request
    ) {
        DeckResponseDTO created = flashcardDeckService.createDeck(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bộ thẻ từ vựng thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Lấy danh sách các bộ thẻ từ vựng của người dùng (tất cả)")
    @GetMapping
    public ResponseEntity<ApiResponse> getUserDecks(@RequestParam(defaultValue = "1") Long userId) {
        List<DeckResponseDTO> decks = flashcardDeckService.getUserDecks(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bộ thẻ thành công")
                .data(decks)
                .build());
    }

    @Operation(summary = "Lấy danh sách bộ thẻ hệ thống theo từng chủ đề")
    @GetMapping("/system")
    public ResponseEntity<ApiResponse> getSystemTopicDecks() {
        List<DeckResponseDTO> decks = flashcardDeckService.getSystemTopicDecks();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bộ thẻ hệ thống theo chủ đề thành công")
                .data(decks)
                .build());
    }

    @Operation(summary = "Lấy danh sách bộ thẻ cá nhân của tôi (bao gồm Sổ từ đã lưu)")
    @GetMapping("/my-decks")
    public ResponseEntity<ApiResponse> getMyDecks(@RequestParam(defaultValue = "1") Long userId) {
        List<DeckResponseDTO> decks = flashcardDeckService.getMyDecks(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách bộ thẻ cá nhân thành công")
                .data(decks)
                .build());
    }

    @Operation(summary = "Lưu nhanh từ vựng vào bộ thẻ cá nhân")
    @PostMapping("/save-word")
    public ResponseEntity<ApiResponse> saveWordToDeck(
            @RequestParam(defaultValue = "1") Long userId,
            @RequestBody com.englishsmart.learning.dto.request.SaveWordRequestDTO request
    ) {
        DeckCardResponseDTO card = flashcardDeckService.saveWordToDeck(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã lưu từ vựng vào bộ thẻ thành công")
                .data(card)
                .build());
    }


    @Operation(summary = "Xem chi tiết bộ thẻ từ vựng kèm danh sách thẻ")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getDeckById(
            @RequestParam(defaultValue = "1") Long userId,
            @PathVariable("id") Long deckId
    ) {
        DeckResponseDTO deck = flashcardDeckService.getDeckById(userId, deckId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin chi tiết bộ thẻ thành công")
                .data(deck)
                .build());
    }

    @Operation(summary = "Cập nhật tên, mô tả hoặc cài đặt bộ thẻ")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateDeck(
            @RequestParam(defaultValue = "1") Long userId,
            @PathVariable("id") Long deckId,
            @RequestBody DeckRequestDTO request
    ) {
        DeckResponseDTO updated = flashcardDeckService.updateDeck(userId, deckId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật bộ thẻ thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa bộ thẻ từ vựng")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteDeck(
            @RequestParam(defaultValue = "1") Long userId,
            @PathVariable("id") Long deckId
    ) {
        flashcardDeckService.deleteDeck(userId, deckId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa bộ thẻ thành công")
                .build());
    }

    @Operation(summary = "Thêm thẻ mới vào bộ thẻ")
    @PostMapping("/{deckId}/cards")
    public ResponseEntity<ApiResponse> addCardToDeck(
            @RequestParam(defaultValue = "1") Long userId,
            @PathVariable("deckId") Long deckId,
            @RequestBody DeckCardRequestDTO request
    ) {
        DeckCardResponseDTO card = flashcardDeckService.addCardToDeck(userId, deckId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Thêm thẻ mới vào bộ thành công")
                .data(card)
                .build());
    }

    @Operation(summary = "Cập nhật thông tin thẻ trong bộ")
    @PutMapping("/{deckId}/cards/{cardId}")
    public ResponseEntity<ApiResponse> updateCard(
            @RequestParam(defaultValue = "1") Long userId,
            @PathVariable("deckId") Long deckId,
            @PathVariable("cardId") Long cardId,
            @RequestBody DeckCardRequestDTO request
    ) {
        DeckCardResponseDTO updated = flashcardDeckService.updateCard(userId, deckId, cardId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật thẻ thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Xóa thẻ khỏi bộ thẻ")
    @DeleteMapping("/{deckId}/cards/{cardId}")
    public ResponseEntity<ApiResponse> removeCard(
            @RequestParam(defaultValue = "1") Long userId,
            @PathVariable("deckId") Long deckId,
            @PathVariable("cardId") Long cardId
    ) {
        flashcardDeckService.removeCardFromDeck(userId, deckId, cardId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa thẻ khỏi bộ thành công")
                .build());
    }
}
