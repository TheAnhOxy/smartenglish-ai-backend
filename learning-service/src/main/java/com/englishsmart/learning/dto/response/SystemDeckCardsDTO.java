package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Thẻ đang dùng của một bộ thẻ hệ thống (chung cho mọi người học), lưu trong Redis. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemDeckCardsDTO {
    private List<DeckCardResponseDTO> cards;
}
