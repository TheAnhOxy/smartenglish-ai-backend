package com.englishsmart.learning.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonCompletedEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long userId;
    private Long lessonId;
    private String lessonTitle;
    private Integer xpEarned;
    private Integer coinsEarned;
    private OffsetDateTime completedAt;
}
