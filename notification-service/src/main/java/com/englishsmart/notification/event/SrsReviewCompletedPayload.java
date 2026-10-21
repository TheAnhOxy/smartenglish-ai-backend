package com.englishsmart.notification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SrsReviewCompletedPayload implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long cardId;
    private Short rating;
    private Integer repetitions;
    private Integer intervalDays;
    private Integer xpEarned;
    private Integer currentStreak;
}
