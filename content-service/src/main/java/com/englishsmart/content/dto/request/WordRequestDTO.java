package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordRequestDTO {

    @NotBlank(message = "Từ vựng tiếng Anh không được để trống")
    @Size(max = 100, message = "Từ vựng tiếng Anh không được vượt quá 100 ký tự")
    private String word;

    @Size(max = 100, message = "Phiên âm không được vượt quá 100 ký tự")
    private String pronunciation;

    @NotBlank(message = "Từ loại không được để trống (noun, verb, adj, ...)")
    @Size(max = 50, message = "Từ loại không được vượt quá 50 ký tự")
    private String partOfSpeech;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrLevel;

    @NotBlank(message = "Nghĩa tiếng Việt không được để trống")
    @Size(max = 500, message = "Nghĩa tiếng Việt không được vượt quá 500 ký tự")
    private String vietnameseMeaning;

    @Size(max = 500, message = "Định nghĩa tiếng Anh không được vượt quá 500 ký tự")
    private String englishMeaning;

    @Size(max = 100, message = "Chủ đề không được vượt quá 100 ký tự")
    private String topic;

    @Size(max = 1000, message = "Ví dụ tiếng Anh không được vượt quá 1000 ký tự")
    private String exampleEn;

    @Size(max = 1000, message = "Bản dịch ví dụ không được vượt quá 1000 ký tự")
    private String exampleVi;

    private String audioUrl;

    @Size(max = 255, message = "Từ đồng nghĩa không được vượt quá 255 ký tự")
    private String synonyms;

    @Size(max = 255, message = "Từ trái nghĩa không được vượt quá 255 ký tự")
    private String antonyms;

    private List<Object> exercises;
}
