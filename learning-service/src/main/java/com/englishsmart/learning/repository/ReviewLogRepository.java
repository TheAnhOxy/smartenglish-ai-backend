package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.ReviewLog;
import com.englishsmart.learning.entity.SrsState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewLogRepository extends JpaRepository<ReviewLog, Long> {

    List<ReviewLog> findBySrsStateOrderByCreatedAtDesc(SrsState srsState);

    @org.springframework.data.jpa.repository.Query(
            "SELECT COUNT(r) FROM ReviewLog r WHERE r.srsState.userId = :userId AND r.createdAt >= :since")
    long countByUserSince(@org.springframework.data.repository.query.Param("userId") Long userId,
                          @org.springframework.data.repository.query.Param("since") java.time.OffsetDateTime since);
}
