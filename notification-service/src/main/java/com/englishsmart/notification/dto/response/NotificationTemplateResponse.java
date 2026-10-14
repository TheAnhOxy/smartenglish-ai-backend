package com.englishsmart.notification.dto.response;

import com.englishsmart.notification.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationTemplateResponse {
    private Long id;
    private String slug;
    private String titleVi;
    private String bodyVi;
    private String titleEn;
    private String bodyEn;
    private NotificationType notificationType;
    private Boolean isActive;
}
