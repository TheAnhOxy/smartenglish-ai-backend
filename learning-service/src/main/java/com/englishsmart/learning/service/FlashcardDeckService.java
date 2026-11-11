package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.DeckCardRequestDTO;
import com.englishsmart.learning.dto.request.DeckRequestDTO;
import com.englishsmart.learning.dto.response.DeckCardResponseDTO;
import com.englishsmart.learning.dto.response.DeckResponseDTO;

import java.util.List;

public interface FlashcardDeckService {

    DeckResponseDTO createDeck(Long userId, DeckRequestDTO request);

    List<DeckResponseDTO> getUserDecks(Long userId);

    List<DeckResponseDTO> getSystemTopicDecks();

    List<DeckResponseDTO> getMyDecks(Long userId);

    DeckCardResponseDTO saveWordToDeck(Long userId, com.englishsmart.learning.dto.request.SaveWordRequestDTO request);

    DeckResponseDTO getDeckById(Long userId, Long deckId);

    /** Chi tiết bộ thẻ hệ thống (SYSTEM_TOPIC) — công khai cho khách học thử. */
    DeckResponseDTO getSystemDeckById(Long deckId);


    DeckResponseDTO updateDeck(Long userId, Long deckId, DeckRequestDTO request);

    void deleteDeck(Long userId, Long deckId);

    DeckCardResponseDTO addCardToDeck(Long userId, Long deckId, DeckCardRequestDTO request);

    DeckCardResponseDTO updateCard(Long userId, Long deckId, Long cardId, DeckCardRequestDTO request);

    void removeCardFromDeck(Long userId, Long deckId, Long cardId);
}
