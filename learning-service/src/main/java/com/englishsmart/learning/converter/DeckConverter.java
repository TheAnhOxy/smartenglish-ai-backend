package com.englishsmart.learning.converter;

import com.englishsmart.learning.dto.request.DeckCardRequestDTO;
import com.englishsmart.learning.dto.request.DeckRequestDTO;
import com.englishsmart.learning.dto.response.DeckCardResponseDTO;
import com.englishsmart.learning.dto.response.DeckResponseDTO;
import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import com.englishsmart.learning.enums.DeckSource;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DeckConverter {

    private final ModelMapper modelMapper;

    public Deck toDeckEntity(Long userId, DeckRequestDTO request) {
        DeckSource deckSource = DeckSource.MANUAL;
        if (request.getSource() != null) {
            try {
                deckSource = DeckSource.valueOf(request.getSource().toUpperCase());
            } catch (Exception ignored) {}
        }

        return Deck.builder()
                .userId(userId)
                .name(request.getName().trim())
                .description(request.getDescription())
                .source(deckSource)
                .isPublic(request.getIsPublic() != null ? request.getIsPublic() : false)
                .cardCount(0)
                .sharedCode("DECK_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .targetExam(request.getTargetExam() != null ? request.getTargetExam() : "GENERAL")
                .studyMode(request.getStudyMode() != null ? request.getStudyMode() : "srs")
                .build();
    }

    public DeckCard toCardEntity(Deck deck, DeckCardRequestDTO request) {
        return DeckCard.builder()
                .deck(deck)
                .wordId(request.getWordId())
                .customFront(request.getCustomFront())
                .customBack(request.getCustomBack())
                .userNote(request.getUserNote())
                .position(request.getPosition() != null ? request.getPosition() : 1)
                .isSuspended(false)
                .tags(request.getTags() != null ? request.getTags() : Collections.emptyList())
                .imageOverrideUrl(request.getImageOverrideUrl())
                .build();
    }

    public DeckResponseDTO toDeckResponse(Deck deck) {
        DeckResponseDTO response = modelMapper.map(deck, DeckResponseDTO.class);
        if (deck.getSource() != null) {
            response.setSource(deck.getSource().name());
        }
        response.setIsPremium(deck.getIsPremium() != null ? deck.getIsPremium() : false);
        if (deck.getCards() != null) {
            response.setCards(deck.getCards().stream()
                    .map(this::toCardResponse)
                    .collect(Collectors.toList()));
        } else {
            response.setCards(Collections.emptyList());
        }
        return response;
    }

    /**
     * Bản tóm tắt (danh sách bộ thẻ): map tay, KHÔNG chạm deck.getCards().
     * modelMapper sẽ tự đọc trường cards → lazy-load toàn bộ thẻ + SRS của từng bộ (N+1, chậm vài giây).
     */
    public DeckResponseDTO toDeckSummaryResponse(Deck deck) {
        return DeckResponseDTO.builder()
                .id(deck.getId())
                .userId(deck.getUserId())
                .name(deck.getName())
                .description(deck.getDescription())
                .source(deck.getSource() != null ? deck.getSource().name() : null)
                .isPublic(deck.getIsPublic())
                .isPremium(deck.getIsPremium() != null ? deck.getIsPremium() : false)
                .cardCount(deck.getCardCount())
                .sharedCode(deck.getSharedCode())
                .targetExam(deck.getTargetExam())
                .studyMode(deck.getStudyMode())
                .createdAt(deck.getCreatedAt())
                .cards(Collections.emptyList())
                .build();
    }

    public DeckCardResponseDTO toCardResponse(DeckCard card) {
        DeckCardResponseDTO dto = modelMapper.map(card, DeckCardResponseDTO.class);
        if (card.getDeck() != null) {
            dto.setDeckId(card.getDeck().getId());
        }
        // Trạng thái ôn tập là của từng người: chỉ hiển thị trạng thái của chủ bộ thẻ, không lấy của người dùng khác
        if (card.getSrsStates() != null && card.getDeck() != null && card.getDeck().getUserId() != null) {
            Long ownerId = card.getDeck().getUserId();
            card.getSrsStates().stream()
                    .filter(s -> ownerId.equals(s.getUserId()))
                    .findFirst()
                    .ifPresent(state -> applyState(dto, state));
        }
        return dto;
    }

    /** Thẻ kèm trạng thái ôn tập của đúng người học (null nếu là thẻ mới với người đó). */
    public DeckCardResponseDTO toCardResponse(DeckCard card, com.englishsmart.learning.entity.SrsState userState) {
        DeckCardResponseDTO dto = modelMapper.map(card, DeckCardResponseDTO.class);
        if (card.getDeck() != null) {
            dto.setDeckId(card.getDeck().getId());
        }
        if (userState != null) {
            applyState(dto, userState);
        }
        return dto;
    }

    private void applyState(DeckCardResponseDTO dto, com.englishsmart.learning.entity.SrsState state) {
        dto.setIntervalDays(state.getIntervalDays());
        dto.setRepetitions(state.getRepetitions());
        dto.setEaseFactor(state.getEaseFactor() != null ? state.getEaseFactor().doubleValue() : null);
        dto.setDueDate(state.getDueDate());
        dto.setSrsStage(state.getSrsStage() != null ? state.getSrsStage().name() : null);
    }
}
