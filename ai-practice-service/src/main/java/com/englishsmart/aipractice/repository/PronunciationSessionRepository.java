package com.englishsmart.aipractice.repository;

import com.englishsmart.aipractice.entity.PronunciationSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PronunciationSessionRepository extends JpaRepository<PronunciationSession, Long> {

    List<PronunciationSession> findByUserIdOrderByCreatedAtDesc(Long userId);
}
