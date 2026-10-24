package com.englishsmart.learning.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningEventEnvelope<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private String eventId;         // UUID v4
    private String eventType;       // LESSON_COMPLETED, SRS_REVIEW_COMPLETED
    private Integer version;        // Schema version (e.g., 1)
    private Instant occurredAt;     // UTC ISO-8601 timestamp
    private Long userId;            // User ID
    private String correlationId;   // Optional correlation ID for distributed tracing
    private T payload;              // Minimal, clean payload (no secrets, no sensitive PII)
}
