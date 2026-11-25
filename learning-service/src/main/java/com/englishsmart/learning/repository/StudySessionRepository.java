package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface StudySessionRepository extends JpaRepository<StudySession, Long> {

    List<StudySession> findByUserIdAndStartedAtBetweenOrderByStartedAtAsc(
            Long userId, OffsetDateTime start, OffsetDateTime end);

    List<StudySession> findByUserIdOrderByStartedAtDesc(Long userId);

    List<StudySession> findByUserIdAndEndedAtGreaterThanEqual(Long userId, OffsetDateTime since);

    @Query("SELECT COALESCE(SUM(s.durationSec), 0) FROM StudySession s WHERE s.userId = :userId AND s.startedAt >= :since")
    Long sumDurationSecByUserIdSince(@Param("userId") Long userId, @Param("since") OffsetDateTime since);
}
