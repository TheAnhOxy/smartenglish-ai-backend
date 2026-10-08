package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.response.*;
import com.smartenglish.auth.service.AdminStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/stats")
@RequiredArgsConstructor
@Tag(name = "Admin Stats Management", description = "APIs dữ liệu thống kê thật cho Admin Dashboard")
public class AdminStatsController {

    private final AdminStatsService adminStatsService;

    @Operation(summary = "Lấy dữ liệu tổng quan KPI (DAU, MAU, Doanh thu, Tỷ lệ chuyển đổi)")
    @GetMapping("/overview")
    public ResponseEntity<ApiResponse> getOverview() {
        AdminDashboardOverviewDTO overview = adminStatsService.getOverview();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thống kê tổng quan thành công")
                .data(overview)
                .build());
    }

    @Operation(summary = "Lấy biểu đồ người dùng hoạt động 7 ngày gần nhất")
    @GetMapping("/active-users")
    public ResponseEntity<ApiResponse> getActiveUsers() {
        List<AdminActiveUsersDTO> list = adminStatsService.getActiveUsers();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách người dùng hoạt động thành công")
                .data(list)
                .build());
    }

    @Operation(summary = "Lấy tỷ lệ sử dụng các tính năng chính")
    @GetMapping("/feature-usage")
    public ResponseEntity<ApiResponse> getFeatureUsage() {
        List<AdminFeatureUsageDTO> list = adminStatsService.getFeatureUsage();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy tỷ lệ sử dụng tính năng thành công")
                .data(list)
                .build());
    }

    @Operation(summary = "Lấy danh sách hoạt động học viên & hệ thống gần đây")
    @GetMapping("/recent-activity")
    public ResponseEntity<ApiResponse> getRecentActivity(@RequestParam(defaultValue = "4") int limit) {
        List<AdminRecentActivityDTO> list = adminStatsService.getRecentActivity(limit);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy hoạt động gần đây thành công")
                .data(list)
                .build());
    }
}
