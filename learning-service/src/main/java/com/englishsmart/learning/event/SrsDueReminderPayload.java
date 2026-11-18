package com.englishsmart.learning.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Số thẻ flashcard đến hạn ôn của một học viên trong ngày. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SrsDueReminderPayload implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long dueCount;
    /** Ngày nhắc (yyyy-MM-dd, giờ Việt Nam). */
    private String reminderDate;
}
