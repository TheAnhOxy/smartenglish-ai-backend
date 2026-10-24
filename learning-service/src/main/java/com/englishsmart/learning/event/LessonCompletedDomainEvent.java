package com.englishsmart.learning.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LessonCompletedDomainEvent {
    private final LearningEventEnvelope<LessonCompletedPayload> envelope;
}
