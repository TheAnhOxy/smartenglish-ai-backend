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
    /** Hệ số dễ SM-2 hiện tại (để app hiển thị khoảng ôn tiếp theo cho từng mức). */
    private Double easeFactor;
    /** true nếu người học chưa ôn thẻ này lần nào (dùng trong hàng đợi ôn tập). */
    private Boolean isNew;
}
