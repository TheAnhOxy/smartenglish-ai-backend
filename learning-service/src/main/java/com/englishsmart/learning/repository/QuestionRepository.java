package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.Question;
import com.englishsmart.learning.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByQuiz(Quiz quiz);

    long countByQuiz(Quiz quiz);
}
