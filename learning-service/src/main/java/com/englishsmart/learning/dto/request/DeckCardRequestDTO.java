package com.englishsmart.learning.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeckCardRequestDTO {

    private Long wordId;
    private String customFront;
    private String customBack;
    private String userNote;
    private Short position;
    private List<String> tags;
    private String imageOverrideUrl;
}
