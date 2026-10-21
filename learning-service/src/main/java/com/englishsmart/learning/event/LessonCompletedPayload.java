package com.englishsmart.learning.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonCompletedPayload implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long lessonId;
    private String lessonTitle;
    private Integer xpEarned;
    private Integer coinsEarned;
    private Long newTotalXp;
    private Integer newLevel;
}
