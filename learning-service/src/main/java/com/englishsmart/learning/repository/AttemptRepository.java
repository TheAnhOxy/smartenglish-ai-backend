package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Attempt;
import com.englishsmart.learning.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    List<Attempt> findByUserIdOrderByStartedAtDesc(Long userId);

    Optional<Attempt> findByIdAndUserId(Long id, Long userId);

    List<Attempt> findByQuizAndUserId(Quiz quiz, Long userId);

    long countByUserId(Long userId);
}
