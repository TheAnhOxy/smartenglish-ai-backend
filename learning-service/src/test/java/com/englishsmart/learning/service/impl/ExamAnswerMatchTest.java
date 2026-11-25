package com.englishsmart.learning.service.impl;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamAnswerMatchTest {

    @Test
    void keyMatchesKey() {
        assertTrue(ExamAttemptServiceImpl.answerMatches("b", "B", null));
    }

    @Test
    void keyMatchesTextAnswerWithStringOptions() {
        List<String> options = List.of("to whom", "whom", "who", "which");
        assertTrue(ExamAttemptServiceImpl.answerMatches("A", "to whom", options));
        assertFalse(ExamAttemptServiceImpl.answerMatches("B", "to whom", options));
    }

    @Test
    void keyMatchesTextAnswerWithObjectOptions() {
        List<Map<String, Object>> options = List.of(
                Map.of("key", "A", "text", "must"),
                Map.of("key", "B", "text", "might"));
        assertTrue(ExamAttemptServiceImpl.answerMatches("A", "must", options));
        assertFalse(ExamAttemptServiceImpl.answerMatches("B", "must", options));
    }

    @Test
    void articleAnswerIsNotMistakenForKey() {
        List<String> options = List.of("the", "a", "an");
        assertFalse(ExamAttemptServiceImpl.answerMatches("A", "a", options));
        assertTrue(ExamAttemptServiceImpl.answerMatches("B", "a", options));
        assertTrue(ExamAttemptServiceImpl.answerMatches("C", "an", options));
    }

    @Test
    void keyAnswerStillWorksWithOptions() {
        List<String> options = List.of("go", "went", "gone");
        assertTrue(ExamAttemptServiceImpl.answerMatches("b", "B", options));
        assertFalse(ExamAttemptServiceImpl.answerMatches("A", "B", options));
    }

    @Test
    void emptyAnswerNeverMatches() {
        assertFalse(ExamAttemptServiceImpl.answerMatches(" ", "A", List.of("x")));
    }
}
