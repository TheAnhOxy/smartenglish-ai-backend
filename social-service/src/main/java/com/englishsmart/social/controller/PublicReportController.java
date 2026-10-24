package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.CreateReportRequest;
import com.englishsmart.social.dto.response.AdminReportResponseDTO;
import com.englishsmart.social.service.ReportService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping(value = {"/social/reports", "/api/v1/social/reports"})
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Public Reports Controller", description = "API Học viên/Người dùng gửi báo cáo vi phạm cộng đồng")
public class PublicReportController {

    private final ReportService reportService;
    private final com.englishsmart.social.security.JwtIdentityService identityService;

    @PostMapping
    @Operation(summary = "Gửi báo cáo vi phạm bài viết, bình luận hoặc tài khoản")
    public ResponseEntity<Map<String, Object>> submitReport(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody CreateReportRequest req
    ) {
        if (authorization != null && !authorization.isBlank()) {
            try {
                var actor = identityService.requireUser(authorization);
                req.setReporterId(actor.id());
                req.setReporterName(actor.displayName());
            } catch (Exception ignored) {}
        }
        AdminReportResponseDTO created = reportService.createReport(req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("message", "Cảm ơn bạn đã gửi báo cáo. Ban quản trị sẽ kiểm duyệt trong thời gian sớm nhất.");
        res.put("data", created);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }
}
