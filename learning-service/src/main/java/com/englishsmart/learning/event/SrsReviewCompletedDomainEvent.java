package com.englishsmart.learning.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class SrsReviewCompletedDomainEvent {
    private final LearningEventEnvelope<SrsReviewCompletedPayload> envelope;
}
