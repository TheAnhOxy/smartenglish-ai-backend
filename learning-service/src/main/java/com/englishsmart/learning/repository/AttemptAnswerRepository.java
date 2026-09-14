package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Attempt;
import com.englishsmart.learning.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {

    List<AttemptAnswer> findByAttempt(Attempt attempt);
}
