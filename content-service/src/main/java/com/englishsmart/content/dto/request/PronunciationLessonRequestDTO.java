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
public class PronunciationLessonRequestDTO {

    @NotBlank(message = "Tên bài học không được để trống")
    @Size(max = 300, message = "Tên bài học không được vượt quá 300 ký tự")
    private String title;

    @Size(max = 100, message = "Ký hiệu IPA không được vượt quá 100 ký tự")
    private String ipaSymbol;

    @Size(max = 60)
    private String category;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrLevel;

    private String description;

    private String mouthShapeGuide;

    private Integer aiMinScoreThreshold;

    /** [{word: "About", ipa: "/əˈbaʊt/", meaning: "Về, khoảng"}, ...] */
    private List<Map<String, Object>> sampleWords;

    /** [{text: "A cup of tea...", ipa: "/ə kʌp əv tiː.../"}, ...] */
    private List<Map<String, Object>> sampleSentences;

    private String audioSampleUrl;

    private String imageUrl;

    @Pattern(regexp = "^(published|draft)?$", message = "Trạng thái phải là 'published' hoặc 'draft'")
    private String status;

    private Integer audioSampleCount;

    private Long createdBy;

    @Size(max = 200)
    private String authorName;

    @Size(max = 200)
    private String authorEmail;
}
