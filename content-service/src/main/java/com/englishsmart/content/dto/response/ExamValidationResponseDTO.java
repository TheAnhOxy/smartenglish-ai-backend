package com.englishsmart.content.dto.response;

import com.englishsmart.content.service.exam.ToeicExamValidator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/** Kết quả kiểm tra một đề trước khi lưu / xuất bản. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamValidationResponseDTO {
    private boolean valid;
    private int totalQuestions;
    private List<ToeicExamValidator.Issue> errors;
    private List<ToeicExamValidator.Issue> warnings;
    private Map<Integer, Integer> partCounts;
    private Map<String, Integer> answerCounts;
    /** Đề đang có trong hệ thống trùng nhiều câu với đề này. */
    private List<DuplicateExam> duplicates;
    /** Câu hỏi sau khi chuẩn hoá — trang quản trị dùng để xem trước. */
    private List<Map<String, Object>> questions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DuplicateExam {
        private Long id;
        private String title;
        private String status;
        private int sharedQuestions;
    }
}
