package com.englishsmart.notification.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendEmailRequest {
    private String to;
    private String subject;
    private String htmlContent;
    private String templateType; // WELCOME, PAYMENT_RECEIPT, HOMEWORK_REMINDER, GENERAL
    private Map<String, Object> templateVariables;
}
