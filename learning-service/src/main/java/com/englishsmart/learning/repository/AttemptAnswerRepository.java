package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Attempt;
import com.englishsmart.learning.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {

    List<AttemptAnswer> findByAttempt(Attempt attempt);

    @Query("SELECT a FROM AttemptAnswer a JOIN FETCH a.question q JOIN FETCH a.attempt att " +
           "WHERE att.userId = :userId AND a.isCorrect = false ORDER BY att.submittedAt DESC")
    List<AttemptAnswer> findRecentWrongAnswersWithQuestion(@Param("userId") Long userId, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT COUNT(a) FROM AttemptAnswer a JOIN a.attempt att WHERE att.userId = :userId")
    Long countTotalAnswersByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(a) FROM AttemptAnswer a JOIN a.attempt att WHERE att.userId = :userId AND a.isCorrect = true")
    Long countCorrectAnswersByUserId(@Param("userId") Long userId);

    @Query("SELECT AVG(a.responseTimeMs) FROM AttemptAnswer a JOIN a.attempt att WHERE att.userId = :userId")
    Double findAvgResponseTimeMsByUserId(@Param("userId") Long userId);
}
