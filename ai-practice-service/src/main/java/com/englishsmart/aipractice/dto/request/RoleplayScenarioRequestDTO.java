package com.englishsmart.aipractice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleplayScenarioRequestDTO {

    @NotBlank(message = "Tiêu đề tiếng Anh không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Anh không được vượt quá 200 ký tự")
    private String titleEn;

    @NotBlank(message = "Tiêu đề tiếng Việt không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Việt không được vượt quá 200 ký tự")
    private String titleVi;

    private String descriptionEn;
    private String descriptionVi;

    private String category; // Công việc, Đời sống, Du lịch, Giao tiếp, Luyện thi...

    @NotBlank(message = "Trình độ CEFR không được để trống")
    private String cefrLevel; // A1, A2, B1, B2, C1, C2

    private String aiPersona; // Tên nhân vật AI

    @NotBlank(message = "Tên nhân vật đối tác không được để trống")
    private String partnerName; // Tên đối tác (VD: Patricia)

    private String partnerRole; // Vai trò đối tác (VD: New colleague)
    private String partnerAvatarUrl;

    @NotBlank(message = "Câu mở màn của AI không được để trống")
    private String openingLine; // Câu chào đầu của AI

    private List<String> suggestedKeywords; // Từ vựng gợi ý
    private String userGuideText; // Hướng dẫn học viên
    private String systemPrompt; // Chỉ đạo Gemini AI

    private String defaultVoice; // us_harper, us_daniel, us_hannah...
    private String defaultSpeed; // slow, normal, fast
    private Boolean allowAutoEnd;

    private String imageUrl; // Ảnh minh họa bối cảnh
    private Boolean isPremium;
    private Boolean isPublished;
}
