package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.BulkResolveReportRequest;
import com.englishsmart.social.dto.request.ResolveReportRequest;
import com.englishsmart.social.dto.response.AdminReportResponseDTO;
import com.englishsmart.social.dto.response.AdminReportStatsDTO;
import com.englishsmart.social.service.ReportService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping(value = {"/admin/reports", "/social/admin/reports", "/api/v1/admin/reports"})
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Admin Reports Controller", description = "APIs Quản trị viên xử lý báo cáo vi phạm cộng đồng & người dùng")
public class AdminReportController {

    private final ReportService reportService;
    private final com.englishsmart.social.security.JwtIdentityService identityService;

    @GetMapping
    @Operation(summary = "Lấy danh sách báo cáo vi phạm với bộ lọc và phân trang")
    public ResponseEntity<Map<String, Object>> getReports(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String contentType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        identityService.requireAdmin(authorization);
        List<AdminReportResponseDTO> reports = reportService.getReports(search, status, severity, contentType, page, size);
        long total = reportService.getTotalReportsCount(search, status, severity, contentType);
        int totalPages = (int) Math.ceil((double) total / Math.max(1, size));

        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", reports);
        res.put("total", total);
        res.put("page", page);
        res.put("size", size);
        res.put("totalPages", Math.max(1, totalPages));
        return ResponseEntity.ok(res);
    }

    @GetMapping("/stats")
    @Operation(summary = "Lấy thống kê chỉ số báo cáo vi phạm (Đang chờ, Đã xử lý, Tỷ lệ)")
    public ResponseEntity<Map<String, Object>> getReportStats(
            @RequestHeader("Authorization") String authorization
    ) {
        identityService.requireAdmin(authorization);
        AdminReportStatsDTO stats = reportService.getReportStats();
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", stats);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết một báo cáo vi phạm kèm trích dẫn nội dung")
    public ResponseEntity<Map<String, Object>> getReportById(
            @PathVariable String id,
            @RequestHeader("Authorization") String authorization
    ) {
        identityService.requireAdmin(authorization);
        AdminReportResponseDTO report = reportService.getReportById(id);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", report);
        return ResponseEntity.ok(res);
    }

    @PutMapping("/{id}/resolve")
    @Operation(summary = "Xử lý báo cáo vi phạm (Ẩn nội dung, Cảnh cáo, Khóa tài khoản, Bỏ qua)")
    public ResponseEntity<Map<String, Object>> resolveReport(
            @PathVariable String id,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody ResolveReportRequest req
    ) {
        var admin = identityService.requireAdmin(authorization);
        req.setReviewedBy(admin.id());
        AdminReportResponseDTO resolved = reportService.resolveReport(id, req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("message", "Xử lý báo cáo vi phạm thành công");
        res.put("data", resolved);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/bulk-action")
    @Operation(summary = "Xử lý hàng loạt các báo cáo vi phạm đã chọn")
    public ResponseEntity<Map<String, Object>> bulkAction(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody BulkResolveReportRequest req
    ) {
        var admin = identityService.requireAdmin(authorization);
        req.setReviewedBy(admin.id());
        Map<String, Object> result = reportService.bulkResolveReports(req);
        return ResponseEntity.ok(result);
    }
}

