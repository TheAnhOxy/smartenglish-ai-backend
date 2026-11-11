package com.englishsmart.learning.controller;

import com.englishsmart.learning.dto.request.DeckCardRequestDTO;
import com.englishsmart.learning.dto.request.DeckRequestDTO;
import com.englishsmart.learning.dto.request.SaveWordRequestDTO;
import com.englishsmart.learning.dto.response.ApiResponse;
import com.englishsmart.learning.dto.response.DeckCardResponseDTO;
import com.englishsmart.learning.dto.response.DeckResponseDTO;
import com.englishsmart.learning.security.JwtIdentityService;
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
    private final JwtIdentityService identityService;

    @Operation(summary = "Tạo bộ thẻ từ vựng mới")
    @PostMapping
    public ResponseEntity<ApiResponse> createDeck(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody DeckRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
        DeckResponseDTO created = flashcardDeckService.createDeck(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo bộ thẻ từ vựng thành công")
                .data(created)
                .build());
    }

    @Operation(summary = "Lấy danh sách các bộ thẻ từ vựng của người dùng (tất cả)")
    @GetMapping
    public ResponseEntity<ApiResponse> getUserDecks(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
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

    @Operation(summary = "Chi tiết bộ thẻ hệ thống kèm danh sách thẻ (không cần đăng nhập)")
    @GetMapping("/system/{id}")
    public ResponseEntity<ApiResponse> getSystemDeckById(@PathVariable("id") Long deckId) {
        DeckResponseDTO deck = flashcardDeckService.getSystemDeckById(deckId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết bộ thẻ hệ thống thành công")
                .data(deck)
                .build());
    }

    @Operation(summary = "Lấy danh sách bộ thẻ cá nhân của tôi (bao gồm Sổ từ đã lưu)")
    @GetMapping("/my-decks")
    public ResponseEntity<ApiResponse> getMyDecks(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = identityService.requireUser(authorization).id();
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody SaveWordRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long deckId
    ) {
        Long userId = identityService.requireUser(authorization).id();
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long deckId,
            @RequestBody DeckRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") Long deckId
    ) {
        Long userId = identityService.requireUser(authorization).id();
        flashcardDeckService.deleteDeck(userId, deckId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa bộ thẻ thành công")
                .build());
    }

    @Operation(summary = "Thêm thẻ mới vào bộ thẻ")
    @PostMapping("/{deckId}/cards")
    public ResponseEntity<ApiResponse> addCardToDeck(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("deckId") Long deckId,
            @RequestBody DeckCardRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("deckId") Long deckId,
            @PathVariable("cardId") Long cardId,
            @RequestBody DeckCardRequestDTO request
    ) {
        Long userId = identityService.requireUser(authorization).id();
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("deckId") Long deckId,
            @PathVariable("cardId") Long cardId
    ) {
        Long userId = identityService.requireUser(authorization).id();
        flashcardDeckService.removeCardFromDeck(userId, deckId, cardId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa thẻ khỏi bộ thành công")
                .build());
    }

    @Operation(summary = "Admin xem danh sách bộ thẻ của người dùng khác")
    @GetMapping("/admin/users/{targetUserId}")
    public ResponseEntity<ApiResponse> getAdminUserDecks(
            @PathVariable("targetUserId") Long targetUserId,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        identityService.requireAdmin(authorization);
        List<DeckResponseDTO> decks = flashcardDeckService.getUserDecks(targetUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Admin lấy danh sách bộ thẻ của người dùng thành công")
                .data(decks)
                .build());
    }
}
