package com.englishsmart.content.dto.request;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFilterDTO {

    private String search;
    private String category;
    private String cefrLevel;
    private String status;
    private String sortBy;

    @Builder.Default
    private int page = 1;

    @Builder.Default
    private int size = 8;

    @Builder.Default
    private boolean trash = false;
}
