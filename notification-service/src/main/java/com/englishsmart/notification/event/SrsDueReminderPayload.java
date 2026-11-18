package com.englishsmart.notification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Sự kiện learning.srs-due-reminder.v1: số thẻ flashcard đến hạn ôn của học viên trong ngày. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SrsDueReminderPayload implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long dueCount;
    private String reminderDate;
}
