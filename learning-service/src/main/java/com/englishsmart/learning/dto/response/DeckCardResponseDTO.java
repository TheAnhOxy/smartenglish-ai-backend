package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeckCardResponseDTO {

    private Long id;
    private Long deckId;
    private Long wordId;
    private String customFront;
    private String customBack;
    private String userNote;
    private Short position;
    private Boolean isSuspended;
    private List<String> tags;
    private String imageOverrideUrl;

    // Trạng thái SRS hiện tại
    private Integer intervalDays;
    private Integer repetitions;
    private LocalDate dueDate;
    private String srsStage;
}
