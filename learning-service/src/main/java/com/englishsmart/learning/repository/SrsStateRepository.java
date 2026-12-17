package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.DeckCard;
import com.englishsmart.learning.entity.SrsState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SrsStateRepository extends JpaRepository<SrsState, Long> {

    Optional<SrsState> findByUserIdAndDeckCard(Long userId, DeckCard deckCard);

    long countByUserIdAndLearnedAtGreaterThanEqual(Long userId, java.time.OffsetDateTime since);

    @Query("SELECT s FROM SrsState s JOIN FETCH s.deckCard c JOIN FETCH c.deck d " +
           "WHERE s.userId = :userId AND (:deckId IS NULL OR d.id = :deckId) " +
           "AND (s.dueDate IS NULL OR s.dueDate <= :today) " +
           "AND (c.isSuspended IS NULL OR c.isSuspended = false) " +
           "ORDER BY s.dueDate ASC")
    List<SrsState> findDueCardsForUser(@Param("userId") Long userId, @Param("deckId") Long deckId, @Param("today") LocalDate today);

    long countByUserId(Long userId);

    /** Toàn bộ trạng thái ôn tập của một người học trong một bộ thẻ. */
    @Query("SELECT s FROM SrsState s JOIN FETCH s.deckCard c WHERE s.userId = :userId AND c.deck.id = :deckId")
    List<SrsState> findByUserIdAndDeckId(@Param("userId") Long userId, @Param("deckId") Long deckId);

    /** Số thẻ đến hạn ôn (dueDate <= hôm nay) theo từng học viên: [userId, count]. */
    @Query("SELECT s.userId, COUNT(s) FROM SrsState s JOIN s.deckCard c " +
           "WHERE (s.dueDate IS NULL OR s.dueDate <= :today) " +
           "AND (c.isSuspended IS NULL OR c.isSuspended = false) GROUP BY s.userId")
    List<Object[]> countDueCardsByUser(@Param("today") LocalDate today);

    long countByUserIdAndSrsStage(Long userId, com.englishsmart.learning.enums.SrsStage srsStage);

    List<SrsState> findTop15ByUserIdOrderByLapsesDesc(Long userId);

    List<SrsState> findByUserId(Long userId);
}
