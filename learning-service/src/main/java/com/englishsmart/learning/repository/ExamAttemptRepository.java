package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {

    Optional<ExamAttempt> findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(
            Long userId,
            Long examId,
            ExamAttemptStatus status
    );

    Page<ExamAttempt> findByUserIdOrderByStartedAtDesc(Long userId, Pageable pageable);

    Page<ExamAttempt> findByUserIdAndExamIdOrderByStartedAtDesc(Long userId, Long examId, Pageable pageable);

    List<ExamAttempt> findByUserIdAndExamId(Long userId, Long examId);
    List<ExamAttempt> findByUserIdAndStatusOrderBySubmittedAtDesc(Long userId, ExamAttemptStatus status);

    /** Lượt kiểm tra đầu vào gần nhất đã chấm (chỉ bài đầu vào mới có cefrLevel). */
    Optional<ExamAttempt> findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(Long userId, ExamAttemptStatus status);

    long countByUserIdAndSubmittedAtGreaterThanEqual(Long userId, java.time.OffsetDateTime since);

    List<ExamAttempt> findByUserIdAndSubmittedAtGreaterThanEqual(Long userId, java.time.OffsetDateTime since);
}
