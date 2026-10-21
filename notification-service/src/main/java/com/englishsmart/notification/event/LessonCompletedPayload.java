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
public class LessonCompletedPayload implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long lessonId;
    private String lessonTitle;
    private Integer xpEarned;
    private Integer coinsEarned;
    private Long newTotalXp;
    private Integer newLevel;
}
