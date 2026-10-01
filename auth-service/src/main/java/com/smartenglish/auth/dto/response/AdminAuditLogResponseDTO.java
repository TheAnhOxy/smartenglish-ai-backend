package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminAuditLogResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String logCode;
    private String timestamp;
    private OffsetDateTime createdAt;

    // Actor information
    private Long actorId;
    private String user;
    private String userName;
    private String userRole;
    private String userRoleLabel;
    private String userAvatar;
    private String userInitials;
    private String avatarColor;

    // Action and presentation
    private String action;
    private String actionLabel;
    private String actionTone;
    private String actionType;
    private String severity;

    // Target information
    private String targetService;
    private String targetType;
    private Long targetId;
    private String reason;
    private String ipAddress;
    private String device;

    // Detailed payload for modal/drawer inspection
    private Map<String, Object> details;
}
