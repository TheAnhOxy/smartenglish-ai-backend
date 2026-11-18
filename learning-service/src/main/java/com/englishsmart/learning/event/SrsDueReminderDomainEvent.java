package com.englishsmart.learning.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class SrsDueReminderDomainEvent {
    private final LearningEventEnvelope<SrsDueReminderPayload> envelope;
}
