package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.dto.response.AdminAuditLogResponseDTO;
import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.entity.AdminAuditLog;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.repository.AdminAuditLogRepository;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.service.AdminAuditLogService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuditLogServiceImpl implements AdminAuditLogService {

    public static final String CACHE_AUDIT_LOGS_PAGE = "admin_audit_logs_page";
    public static final String CACHE_AUDIT_LOG_DETAIL = "admin_audit_log_detail";

    private final AdminAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_AUDIT_LOGS_PAGE, key = "{#page, #size, #dateRange, #userRole, #actionType, #severity, #search}")
    public PageResponseDTO<AdminAuditLogResponseDTO> getAuditLogs(
            int page,
            int size,
            String dateRange,
            String userRole,
            String actionType,
            String severity,
            String search
    ) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.max(1, size);
        Pageable pageable = PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<AdminAuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Lọc theo Date Range
            if (dateRange != null && !dateRange.isBlank() && !"all".equalsIgnoreCase(dateRange)) {
                OffsetDateTime now = OffsetDateTime.now();
                OffsetDateTime threshold = switch (dateRange.toLowerCase()) {
                    case "24h" -> now.minusHours(24);
                    case "7d" -> now.minusDays(7);
                    case "30d" -> now.minusDays(30);
                    default -> null;
                };
                if (threshold != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), threshold));
                }
            }

            // 2. Lọc theo User Role
            if (userRole != null && !userRole.isBlank() && !"all".equalsIgnoreCase(userRole)) {
                try {
                    UserRole roleEnum = UserRole.fromValue(userRole);
                    predicates.add(cb.equal(root.get("actor").get("role"), roleEnum));
                } catch (Exception ignored) {
                }
            }

            // 3. Lọc theo Action Type
            if (actionType != null && !actionType.isBlank() && !"all".equalsIgnoreCase(actionType)) {
                String actType = actionType.toLowerCase();
                String actPattern = "%" + actType + "%";
                if ("delete".equalsIgnoreCase(actType)) {
                    predicates.add(cb.or(
                            cb.like(cb.lower(root.get("action")), "%delete%"),
                            cb.like(cb.lower(root.get("action")), "%remove%"),
                            cb.like(cb.lower(root.get("action")), "%xóa%"),
                            cb.like(cb.lower(root.get("action")), "%xoá%")
                    ));
                } else if ("approve".equalsIgnoreCase(actType)) {
                    predicates.add(cb.or(
                            cb.like(cb.lower(root.get("action")), "%approve%"),
                            cb.like(cb.lower(root.get("action")), "%duyệt%"),
                            cb.like(cb.lower(root.get("action")), "%accept%")
                    ));
                } else if ("auth".equalsIgnoreCase(actType)) {
                    predicates.add(cb.or(
                            cb.like(cb.lower(root.get("action")), "%auth%"),
                            cb.like(cb.lower(root.get("action")), "%login%"),
                            cb.like(cb.lower(root.get("action")), "%lock%"),
                            cb.like(cb.lower(root.get("action")), "%unlock%")
                    ));
                } else if ("update".equalsIgnoreCase(actType)) {
                    predicates.add(cb.or(
                            cb.like(cb.lower(root.get("action")), "%update%"),
                            cb.like(cb.lower(root.get("action")), "%upgrade%"),
                            cb.like(cb.lower(root.get("action")), "%edit%"),
                            cb.like(cb.lower(root.get("action")), "%modify%")
                    ));
                } else {
                    predicates.add(cb.like(cb.lower(root.get("action")), actPattern));
                }
            }

            // 4. Lọc theo Search Keyword
            if (search != null && !search.isBlank()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("action")), searchPattern),
                        cb.like(cb.lower(root.get("reason")), searchPattern),
                        cb.like(cb.lower(root.get("actor").get("displayName")), searchPattern),
                        cb.like(cb.lower(root.get("actor").get("username")), searchPattern),
                        cb.like(cb.lower(root.get("targetType")), searchPattern),
                        cb.like(cb.lower(root.get("targetService")), searchPattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<AdminAuditLog> pageResult = auditLogRepository.findAll(spec, pageable);

        List<AdminAuditLogResponseDTO> items = pageResult.getContent().stream()
                .map(this::toDTO)
                // Lọc thêm severity ở tầng application nếu frontend truyền tham số
                .filter(dto -> {
                    if (severity == null || severity.isBlank() || "all".equalsIgnoreCase(severity)) {
                        return true;
                    }
                    return severity.equalsIgnoreCase(dto.getSeverity());
                })
                .toList();

        return PageResponseDTO.<AdminAuditLogResponseDTO>builder()
                .items(items)
                .total(pageResult.getTotalElements())
                .page(page)
                .size(size)
                .totalPages(pageResult.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_AUDIT_LOG_DETAIL, key = "#id")
    public AdminAuditLogResponseDTO getAuditLogById(Long id) {
        return auditLogRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    @Override
    @Transactional
    @CacheEvict(value = CACHE_AUDIT_LOGS_PAGE, allEntries = true)
    public void recordLog(
            Long actorId,
            String action,
            String targetService,
            String targetType,
            Long targetId,
            Map<String, Object> beforeData,
            Map<String, Object> afterData,
            String reason,
            String ipAddress
    ) {
        try {
            User actor = null;
            if (actorId != null) {
                actor = userRepository.findById(actorId).orElse(null);
            }
            if (actor == null) {
                // Mặc định gán cho admin_root (id = 1) nếu actor null
                actor = userRepository.findById(1L).orElse(null);
            }

            if (actor == null) {
                log.warn("Không tìm thấy actor để ghi audit log: action={}", action);
                return;
            }

            AdminAuditLog logEntity = AdminAuditLog.builder()
                    .actor(actor)
                    .action(action)
                    .targetService(targetService)
                    .targetType(targetType)
                    .targetId(targetId)
                    .beforeData(beforeData)
                    .afterData(afterData)
                    .reason(reason)
                    .ipAddress(ipAddress != null ? ipAddress : "127.0.0.1")
                    .build();

            auditLogRepository.save(logEntity);
        } catch (Exception ex) {
            log.error("Lỗi khi ghi nhật ký hoạt động audit log: {}", ex.getMessage(), ex);
        }
    }

    private AdminAuditLogResponseDTO toDTO(AdminAuditLog logEntity) {
        if (logEntity == null) return null;
        User actor = logEntity.getActor();

        String rawAction = logEntity.getAction() != null ? logEntity.getAction() : "";
        String lowerAction = rawAction.toLowerCase();

        String actionType = "update";
        String actionTone = "neutral";
        String severity = "normal";
        String actionLabel = rawAction;

        if (lowerAction.contains("delete") || lowerAction.contains("remove") || lowerAction.contains("xoá") || lowerAction.contains("xóa")) {
            actionType = "delete";
            actionTone = "danger";
            severity = "warning";
            actionLabel = "Xoá tài nguyên";
        } else if (lowerAction.contains("approve") || lowerAction.contains("duyệt")) {
            actionType = "approve";
            actionTone = "info";
            severity = "normal";
            actionLabel = "Phê duyệt nội dung";
        } else if (lowerAction.contains("login") || lowerAction.contains("auth") || lowerAction.contains("lock") || lowerAction.contains("khóa")) {
            actionType = "auth";
            if (lowerAction.contains("failed") || lowerAction.contains("lock") || lowerAction.contains("khóa")) {
                actionTone = "danger";
                severity = "critical";
                actionLabel = lowerAction.contains("lock") ? "Khoá tài khoản vi phạm" : "Đăng nhập thất bại bất thường";
            } else {
                actionTone = "info";
                actionLabel = "Xác thực tài khoản";
            }
        } else if (lowerAction.contains("create") || lowerAction.contains("tạo") || lowerAction.contains("thêm")) {
            actionType = "create";
            actionTone = "info";
            severity = "normal";
            actionLabel = "Tạo mới tài nguyên";
        } else if (lowerAction.contains("upgrade") || lowerAction.contains("nâng cấp")) {
            actionType = "update";
            actionTone = "info";
            severity = "normal";
            actionLabel = "Nâng cấp gói tài khoản";
        }

        String userName = actor != null ? (actor.getDisplayName() != null ? actor.getDisplayName() : actor.getUsername()) : "Quản trị viên";
        String userHandle = actor != null ? (actor.getUsername() != null ? actor.getUsername() : actor.getEmail()) : "admin_root";
        String userRole = actor != null && actor.getRole() != null ? actor.getRole().name().toLowerCase() : "admin";
        String userRoleLabel = switch (userRole) {
            case "admin" -> "Admin";
            case "teacher" -> "Giáo viên";
            case "system" -> "Hệ thống";
            default -> "Học viên";
        };

        String initials = "A";
        if (userName != null && !userName.trim().isEmpty()) {
            String[] parts = userName.trim().split("\\s+");
            initials = parts[parts.length - 1].substring(0, 1).toUpperCase();
        }

        String avatarColor = switch (userRole) {
            case "admin" -> "#ef4444";
            case "teacher" -> "#29A8E8";
            case "system" -> "#64748b";
            default -> "#10b981";
        };

        String timestamp = logEntity.getCreatedAt() != null ? logEntity.getCreatedAt().format(DATE_FORMATTER) : "";

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("targetService", logEntity.getTargetService() != null ? logEntity.getTargetService() : "auth-service");
        details.put("targetType", logEntity.getTargetType() != null ? logEntity.getTargetType() : "N/A");
        details.put("targetId", logEntity.getTargetId() != null ? String.valueOf(logEntity.getTargetId()) : "N/A");
        details.put("reason", logEntity.getReason() != null ? logEntity.getReason() : "Thao tác trên giao diện quản trị");
        if (logEntity.getBeforeData() != null) details.put("beforeData", logEntity.getBeforeData());
        if (logEntity.getAfterData() != null) details.put("afterData", logEntity.getAfterData());

        return AdminAuditLogResponseDTO.builder()
                .id(logEntity.getId())
                .logCode(String.format("LOG-%03d", logEntity.getId()))
                .timestamp(timestamp)
                .createdAt(logEntity.getCreatedAt())
                .actorId(actor != null ? actor.getId() : null)
                .user(userHandle)
                .userName(userName)
                .userRole(userRole)
                .userRoleLabel(userRoleLabel)
                .userAvatar(actor != null ? actor.getAvatarUrl() : null)
                .userInitials(initials)
                .avatarColor(avatarColor)
                .action(rawAction)
                .actionLabel(actionLabel)
                .actionTone(actionTone)
                .actionType(actionType)
                .severity(severity)
                .targetService(logEntity.getTargetService())
                .targetType(logEntity.getTargetType())
                .targetId(logEntity.getTargetId())
                .reason(logEntity.getReason())
                .ipAddress(logEntity.getIpAddress() != null ? logEntity.getIpAddress() : "192.168.1.100")
                .device("Mac OS / Windows Chrome")
                .details(details)
                .build();
    }
}
