package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrammarLessonRequestDTO {

    @NotBlank(message = "Tên bài học ngữ pháp không được để trống")
    @Size(max = 300, message = "Tên bài học không được vượt quá 300 ký tự")
    private String title;

    @NotBlank(message = "Chủ điểm ngữ pháp không được để trống")
    @Size(max = 100, message = "Chủ điểm không được vượt quá 100 ký tự")
    private String topic;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrLevel;

    private String description;

    private String formula;

    /** Danh sách quy tắc trọng tâm: ["Quy tắc 1", "Quy tắc 2"] */
    private List<String> keyRules;

    /** Danh sách ví dụ: [{en: "...", vi: "..."}] */
    private List<Map<String, String>> examples;

    /** Danh sách câu hỏi bài tập: [{question, options, correctIndex, answer, explanation, type}] */
    private List<Map<String, Object>> sampleExercises;

    private Integer exerciseCount;

    @Pattern(regexp = "^(published|draft)?$", message = "Trạng thái phải là 'published' hoặc 'draft'")
    private String status;

    private Long createdBy;

    @Size(max = 200)
    private String authorName;

    @Size(max = 200)
    private String authorEmail;
}
