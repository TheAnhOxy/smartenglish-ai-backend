package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeckCardRepository extends JpaRepository<DeckCard, Long> {

    List<DeckCard> findByDeckOrderByPositionAsc(Deck deck);

    Optional<DeckCard> findByIdAndDeckId(Long id, Long deckId);
}
