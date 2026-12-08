package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.entity.DeckCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface DeckCardRepository extends JpaRepository<DeckCard, Long> {

    List<DeckCard> findByDeckOrderByPositionAsc(Deck deck);

    Optional<DeckCard> findByIdAndDeckId(Long id, Long deckId);

    /** Các wordId đã có trong bộ thẻ, để bổ sung thẻ còn thiếu mà không tạo trùng. */
    @Query("select c.wordId from DeckCard c where c.deck.id = :deckId and c.wordId is not null")
    Set<Long> findWordIdsByDeckId(@Param("deckId") Long deckId);

    @Query("select coalesce(max(c.position), 0) from DeckCard c where c.deck.id = :deckId")
    Number findMaxPositionByDeckId(@Param("deckId") Long deckId);

    long countByDeckId(Long deckId);

    @Query("select count(c) from DeckCard c where c.deck.id = :deckId and (c.isSuspended is null or c.isSuspended = false)")
    long countActiveByDeckId(@Param("deckId") Long deckId);

    @Query("select c from DeckCard c where c.deck.id = :deckId order by c.position asc, c.id asc")
    java.util.List<DeckCard> findAllByDeckIdOrdered(@Param("deckId") Long deckId);

    /** Id các thẻ trong bộ đã có người học (có trạng thái SM-2). */
    @Query("select distinct s.deckCard.id from SrsState s where s.deckCard.deck.id = :deckId")
    Set<Long> findStudiedCardIdsByDeckId(@Param("deckId") Long deckId);
}
