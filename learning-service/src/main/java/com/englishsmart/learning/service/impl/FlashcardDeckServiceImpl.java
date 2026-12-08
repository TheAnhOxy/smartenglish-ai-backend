package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.converter.DeckConverter;
import com.englishsmart.learning.dto.request.DeckCardRequestDTO;
import com.englishsmart.learning.dto.request.DeckRequestDTO;
import com.englishsmart.learning.dto.response.DeckCardResponseDTO;
import com.englishsmart.learning.dto.response.DeckResponseDTO;
import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import com.englishsmart.learning.entity.SrsState;
import com.englishsmart.learning.enums.SrsStage;
import com.englishsmart.learning.exception.ResourceNotFoundException;
import com.englishsmart.learning.repository.DeckCardRepository;
import com.englishsmart.learning.repository.DeckRepository;
import com.englishsmart.learning.repository.SrsStateRepository;
import com.englishsmart.learning.service.FlashcardDeckService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FlashcardDeckServiceImpl implements FlashcardDeckService {

    private final DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final SrsStateRepository srsStateRepository;
    private final DeckConverter deckConverter;
    private final ContentServiceClient contentServiceClient;
    private final org.springframework.data.redis.core.RedisTemplate<String, Object> redisTemplate;

    /** Danh sách thẻ đến hạn được cache 15 phút (SrsPracticeServiceImpl): xóa khi thêm/bớt thẻ của người học. */
    private void evictDueCache(Long userId, Long deckId) {
        if (redisTemplate == null || userId == null) return;
        try {
            redisTemplate.delete("srs:due:" + userId + ":all");
            if (deckId != null) {
                redisTemplate.delete("srs:due:" + userId + ":" + deckId);
                redisTemplate.delete(com.englishsmart.learning.service.SystemDeckSyncService.CARDS_KEY + deckId);
            }
        } catch (Exception e) {
            log.warn("Không xóa được cache thẻ đến hạn của userId {}: {}", userId, e.getMessage());
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = "user_decks", key = "#userId")
    public DeckResponseDTO createDeck(Long userId, DeckRequestDTO request) {
        log.info("Tạo bộ thẻ mới cho userId: {}, name: {}", userId, request.getName());
        Deck deck = deckConverter.toDeckEntity(userId, request);
        deck = deckRepository.save(deck);
        return deckConverter.toDeckResponse(deck);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "user_decks", key = "#userId")
    public List<DeckResponseDTO> getUserDecks(Long userId) {
        log.info("Lấy danh sách tất cả bộ thẻ của userId: {}", userId);
        List<Deck> decks = deckRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return decks.stream()
                .map(deckConverter::toDeckSummaryResponse)
                .collect(Collectors.toList());
    }

    
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "system_decks")
    public List<DeckResponseDTO> getSystemTopicDecks() {
        log.info("Lấy danh sách bộ thẻ hệ thống theo từng chủ đề (SYSTEM_TOPIC)");
        List<Deck> decks = deckRepository.findBySourceOrderByCreatedAtDesc(com.englishsmart.learning.enums.DeckSource.SYSTEM_TOPIC);
        return decks.stream()
                .map(deckConverter::toDeckSummaryResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeckResponseDTO> getMyDecks(Long userId) {
        log.info("Lấy danh sách bộ thẻ cá nhân của userId: {}", userId);
        List<Deck> myDecks = deckRepository.findByUserIdAndSourceNotOrderByCreatedAtDesc(
                userId, com.englishsmart.learning.enums.DeckSource.SYSTEM_TOPIC);

        return myDecks.stream()
                .map(deckConverter::toDeckSummaryResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeckCardResponseDTO saveWordToDeck(Long userId, com.englishsmart.learning.dto.request.SaveWordRequestDTO request) {
        log.info("Lưu nhanh từ vựng '{}' vào bộ thẻ cá nhân của userId: {}", request.getWord(), userId);

        Deck targetDeck;
        if (request.getTargetDeckId() != null) {
            targetDeck = findDeckByIdAndUser(request.getTargetDeckId(), userId);
        } else {
            // Tìm hoặc tạo bộ thẻ "Sổ Từ Vựng Đã Lưu Của Tôi"
            List<Deck> personalDecks = deckRepository.findByUserIdAndSourceNotOrderByCreatedAtDesc(
                    userId, com.englishsmart.learning.enums.DeckSource.SYSTEM_TOPIC);
            if (!personalDecks.isEmpty()) {
                targetDeck = personalDecks.get(0);
            } else {
                targetDeck = Deck.builder()
                        .userId(userId)
                        .name("📖 Sổ Từ Vựng Đã Lưu Của Tôi")
                        .description("Tự động lưu các từ vựng bạn tra cứu, quét từ bài học, bài đọc hoặc chatbot AI.")
                        .source(com.englishsmart.learning.enums.DeckSource.MANUAL)
                        .isPublic(false)
                        .cardCount(0)
                        .studyMode("srs")
                        .targetExam("GENERAL")
                        .build();
                targetDeck = deckRepository.save(targetDeck);
            }
        }

        String frontText = request.getWord() + (request.getIpa() != null && !request.getIpa().isBlank() ? "  " + request.getIpa() : "");
        String backText = request.getMeaningVi() != null ? request.getMeaningVi() : "";
        if (request.getExampleEn() != null && !request.getExampleEn().isBlank()) {
            backText += "\nVí dụ: " + request.getExampleEn();
        }

        DeckCard card = DeckCard.builder()
                .deck(targetDeck)
                .wordId(request.getWordId())
                .customFront(frontText)
                .customBack(backText)
                .userNote(request.getUserNote())
                .position((short) ((targetDeck.getCardCount() != null ? targetDeck.getCardCount() : 0) + 1))
                .isSuspended(false)
                .build();

        card = deckCardRepository.save(card);

        // Khởi tạo trạng thái SRS
        SrsState srsState = SrsState.builder()
                .userId(userId)
                .deckCard(card)
                .intervalDays(1)
                .repetitions(0)
                .easeFactor(BigDecimal.valueOf(2.50))
                .dueDate(LocalDate.now())
                .srsStage(SrsStage.LEARNING)
                .correctCount(0)
                .incorrectCount(0)
                .lapses(0)
                .build();
        srsStateRepository.save(srsState);

        targetDeck.setCardCount((targetDeck.getCardCount() != null ? targetDeck.getCardCount() : 0) + 1);
        deckRepository.save(targetDeck);
        evictDueCache(userId, targetDeck.getId());

        return deckConverter.toCardResponse(card);
    }

    @Override
    @Transactional(readOnly = true)
    public DeckResponseDTO getSystemDeckById(Long deckId) {
        Deck deck = deckRepository.findById(deckId)
                .filter(d -> d.getSource() == com.englishsmart.learning.enums.DeckSource.SYSTEM_TOPIC)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ hệ thống với ID: " + deckId));
        return deckConverter.toDeckResponse(deck);
    }

    @Override
    @Transactional(readOnly = true)
    public DeckResponseDTO getDeckById(Long userId, Long deckId) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ với ID: " + deckId));
        boolean isOwner = deck.getUserId() != null && deck.getUserId().equals(userId);
        boolean isPublic = Boolean.TRUE.equals(deck.getIsPublic());
        boolean isSystem = deck.getSource() == com.englishsmart.learning.enums.DeckSource.SYSTEM_TOPIC;
        if (!isOwner && !isPublic && !isSystem) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập bộ thẻ này");
        }
        return deckConverter.toDeckResponse(deck);
    }


    @Override
    @Transactional
    public DeckResponseDTO updateDeck(Long userId, Long deckId, DeckRequestDTO request) {
        log.info("Cập nhật bộ thẻ ID: {} cho userId: {}", deckId, userId);
        Deck deck = findDeckByIdAndUser(deckId, userId);

        if (request.getName() != null && !request.getName().isBlank()) {
            deck.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            deck.setDescription(request.getDescription());
        }
        if (request.getIsPublic() != null) {
            deck.setIsPublic(request.getIsPublic());
        }
        if (request.getTargetExam() != null) {
            deck.setTargetExam(request.getTargetExam());
        }
        if (request.getStudyMode() != null) {
            deck.setStudyMode(request.getStudyMode());
        }

        deck = deckRepository.save(deck);
        return deckConverter.toDeckResponse(deck);
    }

    @Override
    @Transactional
    public void deleteDeck(Long userId, Long deckId) {
        log.info("Xóa bộ thẻ ID: {} cho userId: {}", deckId, userId);
        Deck deck = findDeckByIdAndUser(deckId, userId);
        deckRepository.delete(deck);
        evictDueCache(userId, deckId);
    }

    @Override
    @Transactional
    public DeckCardResponseDTO addCardToDeck(Long userId, Long deckId, DeckCardRequestDTO request) {
        log.info("Thêm thẻ mới vào bộ thẻ ID: {}", deckId);
        Deck deck = findDeckByIdAndUser(deckId, userId);

        DeckCard card = deckConverter.toCardEntity(deck, request);
        card = deckCardRepository.save(card);

        // Khởi tạo trạng thái SRS cho thẻ vừa tạo
        SrsState srsState = SrsState.builder()
                .userId(userId)
                .deckCard(card)
                .intervalDays(1)
                .repetitions(0)
                .easeFactor(BigDecimal.valueOf(2.50))
                .dueDate(LocalDate.now())
                .srsStage(SrsStage.LEARNING)
                .correctCount(0)
                .incorrectCount(0)
                .lapses(0)
                .build();
        srsStateRepository.save(srsState);
        evictDueCache(userId, deckId);

        // Cập nhật cardCount trong bộ thẻ
        deck.setCardCount((deck.getCardCount() != null ? deck.getCardCount() : 0) + 1);
        deckRepository.save(deck);

        return deckConverter.toCardResponse(card);
    }

    @Override
    @Transactional
    public DeckCardResponseDTO updateCard(Long userId, Long deckId, Long cardId, DeckCardRequestDTO request) {
        log.info("Cập nhật thẻ ID: {} trong bộ thẻ ID: {}", cardId, deckId);
        findDeckByIdAndUser(deckId, userId);
        DeckCard card = deckCardRepository.findByIdAndDeckId(cardId, deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thẻ với ID: " + cardId));

        if (request.getCustomFront() != null) {
            card.setCustomFront(request.getCustomFront());
        }
        if (request.getCustomBack() != null) {
            card.setCustomBack(request.getCustomBack());
        }
        if (request.getUserNote() != null) {
            card.setUserNote(request.getUserNote());
        }
        if (request.getPosition() != null) {
            card.setPosition(request.getPosition());
        }
        if (request.getTags() != null) {
            card.setTags(request.getTags());
        }
        if (request.getImageOverrideUrl() != null) {
            card.setImageOverrideUrl(request.getImageOverrideUrl());
        }

        card = deckCardRepository.save(card);
        return deckConverter.toCardResponse(card);
    }

    @Override
    @Transactional
    public void removeCardFromDeck(Long userId, Long deckId, Long cardId) {
        log.info("Xóa thẻ ID: {} khỏi bộ thẻ ID: {}", cardId, deckId);
        Deck deck = findDeckByIdAndUser(deckId, userId);
        DeckCard card = deckCardRepository.findByIdAndDeckId(cardId, deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thẻ với ID: " + cardId));

        deckCardRepository.delete(card);
        evictDueCache(userId, deckId);

        if (deck.getCardCount() != null && deck.getCardCount() > 0) {
            deck.setCardCount(deck.getCardCount() - 1);
            deckRepository.save(deck);
        }
    }

    private Deck findDeckByIdAndUser(Long deckId, Long userId) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bộ thẻ với ID: " + deckId));
        if (deck.getUserId() == null || !deck.getUserId().equals(userId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "Bạn không có quyền chỉnh sửa bộ thẻ này");
        }
        return deck;
    }
}
