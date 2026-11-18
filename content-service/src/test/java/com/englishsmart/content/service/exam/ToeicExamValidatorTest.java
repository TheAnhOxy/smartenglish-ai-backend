package com.englishsmart.content.service.exam;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class ToeicExamValidatorTest {

    /** Đề TOEIC 200 câu hợp lệ: mỗi câu nội dung riêng, đáp án xoay vòng A–D. */
    public static List<Map<String, Object>> validFullExam() {
        List<Map<String, Object>> qs = new ArrayList<>();
        String[] keys = {"A", "B", "C", "D"};
        for (int n = 1; n <= 200; n++) {
            int part = ToeicExamValidator.expectedPart(n);
            Map<String, Object> q = new LinkedHashMap<>();
            q.put("questionNumber", n);
            q.put("part", part);
            q.put("questionText", part == 1 || part == 2 || part == 6 ? "" : "Question " + n + "?");
            int optionCount = part == 2 ? 3 : 4;
            List<Map<String, Object>> options = new ArrayList<>();
            for (int i = 0; i < optionCount; i++) options.add(Map.of("key", keys[i], "text", "Option " + keys[i] + " of " + n));
            q.put("options", options);
            q.put("correctAnswer", keys[n % optionCount]);
            if (part <= 4) {
                q.put("audioUrl", "https://cdn.example/q" + n + ".mp3");
                // Part 3/4: 3 câu liên tiếp dùng chung một lời thoại
                q.put("audioScript", part >= 3 ? "Talk " + ((n - (part == 3 ? 32 : 71)) / 3) + " part " + part : "Script " + n);
            }
            if (part == 1) q.put("imageUrl", "https://cdn.example/p" + n + ".jpg");
            if (part >= 6) q.put("passageText", "Passage for " + n);
            q.put("explanationVi", "Giải thích " + n);
            qs.add(q);
        }
        return qs;
    }

    @Test
    void validFullExamHasNoErrorsOrWarnings() {
        var report = ToeicExamValidator.validate("TOEIC_FULL", validFullExam());
        assertThat(report.errors()).isEmpty();
        assertThat(report.warnings()).isEmpty();
        assertThat(report.partCounts()).containsEntry(1, 6).containsEntry(2, 25).containsEntry(3, 39)
                .containsEntry(4, 30).containsEntry(5, 30).containsEntry(6, 16).containsEntry(7, 54);
    }

    @Test
    void reportsStructuralErrors() {
        List<Map<String, Object>> qs = validFullExam();
        qs.remove(199);                                     // thiếu câu 200
        qs.get(0).remove("imageUrl");                        // Part 1 không ảnh
        qs.get(7).put("options", List.of(Map.of("key", "A", "text", "x"), Map.of("key", "B", "text", "y"),
                Map.of("key", "C", "text", "z"), Map.of("key", "D", "text", "w")));  // Part 2 có 4 đáp án
        qs.get(110).put("correctAnswer", "E");               // đáp án ngoài lựa chọn
        qs.get(150).remove("passageText");                   // Part 7 thiếu đoạn văn

        var codes = ToeicExamValidator.validate("TOEIC_FULL", qs).errors().stream()
                .map(ToeicExamValidator.Issue::code).toList();
        assertThat(codes).contains("MISSING_NUMBERS", "NO_IMAGE", "OPTION_COUNT", "ANSWER_NOT_IN_OPTIONS", "NO_PASSAGE");
    }

    @Test
    void flagsQuestionsCopiedAcrossClusters() {
        List<Map<String, Object>> qs = validFullExam();
        // Lỗi của Test 6 cũ: mọi cụm Part 3 dùng chung 3 câu hỏi khuôn với cùng bộ đáp án
        for (Map<String, Object> q : qs) {
            int n = (int) q.get("questionNumber");
            if (n >= 32 && n <= 70) {
                q.put("questionText", "What is the problem?");
                q.put("options", List.of(Map.of("key", "A", "text", "An equipment malfunction"),
                        Map.of("key", "B", "text", "A late delivery"), Map.of("key", "C", "text", "A missing file"),
                        Map.of("key", "D", "text", "A billing error")));
            }
        }
        var report = ToeicExamValidator.validate("TOEIC_FULL", qs);
        assertThat(report.errors()).anyMatch(i -> i.code().equals("REPEATED_QUESTION") && i.questionNumbers().size() == 39);
    }

    @Test
    void warnsOnSkewedAnswersAndBadClusters() {
        List<Map<String, Object>> qs = validFullExam();
        qs.forEach(q -> q.put("correctAnswer", "A"));
        qs.get(31).put("audioScript", "A different talk");   // cụm 32–34 bị tách
        var codes = ToeicExamValidator.validate("TOEIC_FULL", qs).warnings().stream()
                .map(ToeicExamValidator.Issue::code).toList();
        assertThat(codes).contains("ANSWER_SKEW", "NO_D_ANSWER", "CLUSTER_SIZE");
    }

    @Test
    void nonToeicExamOnlyChecksGeneralRules() {
        Map<String, Object> q = new LinkedHashMap<>();
        q.put("questionNumber", 1);
        q.put("part", 1);
        q.put("questionText", "Choose the word.");
        q.put("options", List.of(Map.of("key", "A", "text", "must"), Map.of("key", "B", "text", "might")));
        q.put("correctAnswer", "A");
        assertThat(ToeicExamValidator.validate("GRAMMAR", List.of(q)).errors()).isEmpty();
    }

    @Test
    void emptyExamIsAnError() {
        assertThat(ToeicExamValidator.validate("TOEIC_MINI", List.of()).hasErrors()).isTrue();
    }
}
