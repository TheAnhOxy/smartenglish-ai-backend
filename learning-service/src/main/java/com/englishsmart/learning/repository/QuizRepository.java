package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Quiz;
import com.englishsmart.learning.enums.QuizType;
import com.englishsmart.learning.repository.custom.QuizCustomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long>, QuizCustomRepository {

    List<Quiz> findByQuizType(QuizType quizType);

    Page<Quiz> findByQuizType(QuizType quizType, Pageable pageable);
}
