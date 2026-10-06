package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.response.AdminAuditLogResponseDTO;
import com.smartenglish.auth.dto.response.PageResponseDTO;

import java.util.Map;

public interface AdminAuditLogService {

    PageResponseDTO<AdminAuditLogResponseDTO> getAuditLogs(
            int page,
            int size,
            String dateRange,
            String userRole,
            String actionType,
            String severity,
            String search
    );

    AdminAuditLogResponseDTO getAuditLogById(Long id);

    void recordLog(
            Long actorId,
            String action,
            String targetService,
            String targetType,
            Long targetId,
            Map<String, Object> beforeData,
            Map<String, Object> afterData,
            String reason,
            String ipAddress
    );
}
