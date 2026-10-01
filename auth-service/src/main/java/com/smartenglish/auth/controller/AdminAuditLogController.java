package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.response.AdminAuditLogResponseDTO;
import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.dto.response.PageResponseDTO;
import com.smartenglish.auth.service.AdminAuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/audit-logs")
@RequiredArgsConstructor
@Tag(name = "Admin Audit Log Management", description = "APIs tra cứu và theo dõi nhật ký hoạt động hệ thống")
public class AdminAuditLogController {

    private final AdminAuditLogService adminAuditLogService;

    @Operation(summary = "Lấy danh sách nhật ký hoạt động (lọc theo dateRange, userRole, actionType, severity, search, phân trang)")
    @GetMapping
    public ResponseEntity<ApiResponse> getAuditLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "all") String dateRange,
            @RequestParam(required = false, defaultValue = "all") String userRole,
            @RequestParam(required = false, defaultValue = "all") String actionType,
            @RequestParam(required = false, defaultValue = "all") String severity,
            @RequestParam(required = false) String search
    ) {
        PageResponseDTO<AdminAuditLogResponseDTO> response = adminAuditLogService.getAuditLogs(
                page, size, dateRange, userRole, actionType, severity, search
        );
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách nhật ký hoạt động thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Xem chi tiết một bản ghi nhật ký hoạt động theo ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getAuditLogById(@PathVariable Long id) {
        AdminAuditLogResponseDTO logDTO = adminAuditLogService.getAuditLogById(id);
        if (logDTO == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.builder()
                    .status(HttpStatus.NOT_FOUND.value())
                    .message("Không tìm thấy bản ghi nhật ký hoạt động")
                    .build());
        }
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy chi tiết nhật ký thành công")
                .data(logDTO)
                .build());
    }
}
