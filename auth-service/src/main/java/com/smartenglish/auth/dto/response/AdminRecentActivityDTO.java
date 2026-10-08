package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminRecentActivityDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private UserSummary user;
    private String action;
    private String status; // "success", "done", "pending", "failed"
    private OffsetDateTime occurredAt;
    private BigDecimal amount;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserSummary implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private String displayName;
        private String cefrLevel;
        private String avatarUrl;
    }
}
