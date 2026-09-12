package com.englishsmart.learning.repository.custom;

import com.englishsmart.learning.entity.Quiz;
import com.englishsmart.learning.enums.QuizType;

import java.util.List;

public interface QuizCustomRepository {

    List<Quiz> searchQuizzesWithFilter(QuizType quizType, Boolean isTemplate, String tag);
}
