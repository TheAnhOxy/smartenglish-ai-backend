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

    @Query("SELECT s FROM SrsState s JOIN FETCH s.deckCard c JOIN FETCH c.deck d " +
           "WHERE s.userId = :userId AND (:deckId IS NULL OR d.id = :deckId) " +
           "AND (s.dueDate IS NULL OR s.dueDate <= :today) " +
           "ORDER BY s.dueDate ASC")
    List<SrsState> findDueCardsForUser(@Param("userId") Long userId, @Param("deckId") Long deckId, @Param("today") LocalDate today);
}
