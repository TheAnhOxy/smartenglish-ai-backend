package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String slug;
    private String nameVi;
    private String nameEn;
    private String iconEmoji;
    private String colorHex;
    private Integer wordCount;
}
