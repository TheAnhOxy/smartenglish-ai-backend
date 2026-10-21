package com.englishsmart.learning.service;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.converter.DeckConverter;
import com.englishsmart.learning.dto.request.DeckRequestDTO;
import com.englishsmart.learning.dto.request.SrsReviewRequestDTO;
import com.englishsmart.learning.dto.response.DeckResponseDTO;
import com.englishsmart.learning.dto.response.FlashcardStudyResponseDTO;
import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import com.englishsmart.learning.entity.SrsState;
import com.englishsmart.learning.enums.DeckSource;
import com.englishsmart.learning.enums.SrsStage;
import com.englishsmart.learning.publisher.LearningEventPublisher;
import com.englishsmart.learning.repository.*;
import com.englishsmart.learning.service.impl.FlashcardDeckServiceImpl;
import com.englishsmart.learning.service.impl.SrsPracticeServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FlashcardDeckServiceOwnershipTest {

    @Mock
    private DeckRepository deckRepository;

    @Mock
    private DeckCardRepository deckCardRepository;

    @Mock
    private SrsStateRepository srsStateRepository;

    @Mock
    private ReviewLogRepository reviewLogRepository;

    @Mock
    private UserStatRepository userStatRepository;

    @Mock
    private DeckConverter deckConverter;

    @Mock
    private ContentServiceClient contentServiceClient;

    @Mock
    private LearningEventPublisher learningEventPublisher;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private FlashcardDeckServiceImpl flashcardDeckService;

    @InjectMocks
    private SrsPracticeServiceImpl srsPracticeService;

    @Test
    @DisplayName("User A truy cập deck riêng tư của mình -> Thành công")
    void getDeckById_ownerAccess_success() {
        Deck deck = Deck.builder()
                .id(1L)
                .userId(100L)
                .name("Sổ tay từ vựng của User A")
                .isPublic(false)
                .source(DeckSource.MANUAL)
                .build();

        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));
        when(deckConverter.toDeckResponse(deck)).thenReturn(DeckResponseDTO.builder().id(1L).name("Sổ tay từ vựng của User A").build());

        DeckResponseDTO result = flashcardDeckService.getDeckById(100L, 1L);
        assertNotNull(result);
        assertEquals("Sổ tay từ vựng của User A", result.getName());
    }

    @Test
    @DisplayName("User A truy cập SYSTEM_TOPIC deck -> Thành công dù không phải owner")
    void getDeckById_systemTopicDeck_success() {
        Deck systemDeck = Deck.builder()
                .id(99L)
                .userId(null)
                .name("TOEIC 600 Essential Words")
                .isPublic(false)
                .source(DeckSource.SYSTEM_TOPIC)
                .build();

        when(deckRepository.findById(99L)).thenReturn(Optional.of(systemDeck));
        when(deckConverter.toDeckResponse(systemDeck)).thenReturn(DeckResponseDTO.builder().id(99L).name("TOEIC 600 Essential Words").build());

        DeckResponseDTO result = flashcardDeckService.getDeckById(100L, 99L);
        assertNotNull(result);
        assertEquals("TOEIC 600 Essential Words", result.getName());
    }

    @Test
    @DisplayName("User A cố truy cập deck riêng tư của User B -> Quăng 403 Forbidden")
    void getDeckById_otherUserPrivateDeck_throwsForbidden() {
        Deck userBDeck = Deck.builder()
                .id(2L)
                .userId(200L) // thuộc về User B
                .name("Deck bí mật của User B")
                .isPublic(false)
                .source(DeckSource.MANUAL)
                .build();

        when(deckRepository.findById(2L)).thenReturn(Optional.of(userBDeck));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            flashcardDeckService.getDeckById(100L, 2L); // User A gọi
        });

        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Bạn không có quyền truy cập bộ thẻ này"));
    }

    @Test
    @DisplayName("User A cố sửa deck của User B -> Quăng 403 Forbidden")
    void updateDeck_otherUserDeck_throwsForbidden() {
        Deck userBDeck = Deck.builder()
                .id(2L)
                .userId(200L) // thuộc về User B
                .name("Deck của User B")
                .build();

        when(deckRepository.findById(2L)).thenReturn(Optional.of(userBDeck));

        DeckRequestDTO request = new DeckRequestDTO();
        request.setName("Tên Mới");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            flashcardDeckService.updateDeck(100L, 2L, request);
        });

        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Bạn không có quyền chỉnh sửa bộ thẻ này"));
    }

    @Test
    @DisplayName("SRS Practice: Khi Redis lỗi, hệ thống tự động đọc CSDL thật và không trả dữ liệu mock")
    void getDueCards_redisFailure_fallsBackToDatabase() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenThrow(new RedisConnectionFailureException("Redis connection refused"));

        // Setup CSDL thật trả về 1 thẻ
        DeckCard card = DeckCard.builder().id(10L).customFront("Aberration").customBack("Sự khác thường").build();
        SrsState state = SrsState.builder().id(100L).userId(100L).deckCard(card).srsStage(SrsStage.LEARNING).build();
        when(srsStateRepository.findDueCardsForUser(eq(100L), isNull(), any(LocalDate.class)))
                .thenReturn(List.of(state));

        FlashcardStudyResponseDTO study = srsPracticeService.getDueCardsForStudy(100L, null);

        assertNotNull(study);
        assertEquals(1, study.getTotalDue());
        verify(srsStateRepository).findDueCardsForUser(eq(100L), isNull(), any(LocalDate.class));
    }

    @Test
    @DisplayName("SRS Practice: User A cố ôn tập card thuộc deck riêng tư của User B -> Quăng 403 Forbidden")
    void submitSrsReview_otherUserPrivateDeckCard_throwsForbidden() {
        Deck userBDeck = Deck.builder()
                .id(50L)
                .userId(200L) // deck của User B
                .isPublic(false)
                .source(DeckSource.MANUAL)
                .build();

        DeckCard card = DeckCard.builder()
                .id(10L)
                .deck(userBDeck)
                .customFront("Secret Word")
                .build();

        when(deckCardRepository.findById(10L)).thenReturn(Optional.of(card));

        SrsReviewRequestDTO request = new SrsReviewRequestDTO();
        request.setCardId(10L);
        request.setRating((short) 2);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            srsPracticeService.submitSrsReview(100L, request); // User A gửi review
        });

        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Bạn không có quyền ôn tập thẻ này"));
    }
}
