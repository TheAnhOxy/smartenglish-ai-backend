package com.englishsmart.content.service.exam;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ExamQuestionNormalizerTest {

    private static Map<String, Object> one(Map<String, Object> raw, String category) {
        return ExamQuestionNormalizer.normalize(List.of(raw), category).get(0);
    }

    @Test
    void acceptsFlatSpreadsheetColumns() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("number", "12");
        raw.put("questionText", "  Where is the meeting?  ");
        raw.put("optionA", "In room 3");
        raw.put("optionB", "At noon");
        raw.put("optionC", "Yes, I did");
        raw.put("answer", "(a)");

        Map<String, Object> q = one(raw, "TOEIC_FULL");
        assertThat(q.get("questionNumber")).isEqualTo(12);
        assertThat(q.get("part")).isEqualTo(2);              // suy ra từ số câu
        assertThat(q.get("correctAnswer")).isEqualTo("A");
        assertThat(q.get("questionText")).isEqualTo("Where is the meeting?");
        assertThat(q.get("id")).isEqualTo("q12");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> options = (List<Map<String, Object>>) q.get("options");
        assertThat(options).extracting(o -> o.get("key")).containsExactly("A", "B", "C");
        assertThat(options.get(0)).containsEntry("label", "A").containsEntry("text", "In room 3");
    }

    @Test
    void acceptsStringListAndAnswerByText() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("questionNumber", 101);
        raw.put("part", "PART_5");
        raw.put("options", List.of("(A) prompt", "(B) promptly", "(C) promptness", "(D) prompted"));
        raw.put("correctAnswer", "promptly");

        Map<String, Object> q = one(raw, "TOEIC_FULL");
        assertThat(q.get("part")).isEqualTo(5);
        assertThat(q.get("correctAnswer")).isEqualTo("B");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> options = (List<Map<String, Object>>) q.get("options");
        assertThat(options.get(1).get("text")).isEqualTo("promptly");
    }

    @Test
    void acceptsLetterMapAndIdKeyedOptionsAndIndexAnswer() {
        Map<String, Object> mapStyle = new LinkedHashMap<>();
        mapStyle.put("questionNumber", 1);
        mapStyle.put("options", Map.of("A", "must", "B", "might"));
        mapStyle.put("correctAnswer", 1);
        assertThat(one(mapStyle, "GRAMMAR").get("correctAnswer")).isEqualTo("B");

        Map<String, Object> idStyle = new LinkedHashMap<>();
        idStyle.put("questionNumber", 2);
        idStyle.put("options", List.of(Map.of("id", "A", "text", "extensive"), Map.of("id", "B", "text", "extension")));
        idStyle.put("correctAnswer", "A");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> options = (List<Map<String, Object>>) one(idStyle, "PLACEMENT").get("options");
        assertThat(options).extracting(o -> o.get("key")).containsExactly("A", "B");
        assertThat(options.get(0).get("text")).isEqualTo("extensive");
    }

    @Test
    void keepsUnknownAnswerSoValidatorCanReportIt() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("questionNumber", 3);
        raw.put("options", List.of("x", "y"));
        raw.put("correctAnswer", "maybe");
        assertThat(one(raw, "GRAMMAR").get("correctAnswer")).isEqualTo("maybe");
    }
}
