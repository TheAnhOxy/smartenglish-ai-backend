package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.LessonProgress;
import com.englishsmart.learning.entity.LessonProgressId;
import com.englishsmart.learning.enums.LessonProgressStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonProgressRepository extends JpaRepository<LessonProgress, LessonProgressId> {

    Optional<LessonProgress> findByUserIdAndLessonId(Long userId, Long lessonId);

    List<LessonProgress> findByUserId(Long userId);

    List<LessonProgress> findByUserIdAndStatus(Long userId, LessonProgressStatus status);

    /** Số bài học đã hoàn thành kể từ một thời điểm (dùng cho mục tiêu tuần). */
    @org.springframework.data.jpa.repository.Query(
            "SELECT COUNT(lp) FROM LessonProgress lp WHERE lp.userId = :userId AND lp.status = :status AND lp.completedAt >= :since")
    long countCompletedSince(@org.springframework.data.repository.query.Param("userId") Long userId,
                             @org.springframework.data.repository.query.Param("status") LessonProgressStatus status,
                             @org.springframework.data.repository.query.Param("since") java.time.OffsetDateTime since);
}
