package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/** Hàng đợi ôn tập hôm nay của một người học: thẻ đến hạn trước, sau đó là thẻ mới. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudyQueueResponseDTO {
    private Long deckId;
    private String deckName;
    private int dueCount;
    private int newCount;
    /** Ngày đến hạn gần nhất của các thẻ chưa tới hạn (để báo "lần ôn tiếp theo"). */
    private LocalDate nextDueDate;
    private List<DeckCardResponseDTO> cards;
}
