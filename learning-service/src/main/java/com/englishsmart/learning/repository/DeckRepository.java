package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Deck;
import com.englishsmart.learning.enums.DeckSource;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeckRepository extends JpaRepository<Deck, Long> {

    List<Deck> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Deck> findBySourceOrderByCreatedAtDesc(DeckSource source);

    List<Deck> findByUserIdAndSourceNotOrderByCreatedAtDesc(Long userId, DeckSource source);

    List<Deck> findByUserIdAndSourceOrderByCreatedAtDesc(Long userId, DeckSource source);

    Optional<Deck> findFirstByUserIdAndName(Long userId, String name);

    Optional<Deck> findByIdAndUserId(Long id, Long userId);
}

