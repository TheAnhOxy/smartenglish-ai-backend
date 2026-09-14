package com.englishsmart.payment.controller;

import com.englishsmart.payment.dto.request.SubscribeRequestDTO;
import com.englishsmart.payment.dto.response.ApiResponse;
import com.englishsmart.payment.dto.response.SubscriptionPlanDTO;
import com.englishsmart.payment.dto.response.SubscriptionStatusResponseDTO;
import com.englishsmart.payment.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/payment")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Subscription & Premium Management", description = "APIs Xem các gói dịch vụ Premium, đăng ký nâng cấp gói và kiểm tra quyền hạn Premium")
public class SubscriptionPlanController {

    private final SubscriptionService subscriptionService;

    @Operation(summary = "Xem thông tin các gói dịch vụ Premium", description = "Lấy danh sách các gói dịch vụ Free, Premium Monthly, Premium Yearly kèm bảng so sánh tính năng")
    @GetMapping("/plans")
    public ResponseEntity<ApiResponse> getPlans() {
        List<SubscriptionPlanDTO> plans = subscriptionService.getPlans();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách gói dịch vụ thành công")
                .data(plans)
                .build());
    }

    @Operation(summary = "Đăng ký nâng cấp gói Premium", description = "Khởi tạo và đăng ký gói dịch vụ Premium cho tài khoản")
    @PostMapping("/subscriptions/subscribe")
    public ResponseEntity<ApiResponse> subscribePlan(
            @RequestParam(defaultValue = "1") Long userId,
            @Valid @RequestBody SubscribeRequestDTO request
    ) {
        SubscriptionStatusResponseDTO response = subscriptionService.subscribePlan(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đăng ký gói Premium thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Kiểm tra trạng thái gói Premium hiện tại", description = "Xem thông tin thuê bao, ngày hết hạn và danh sách quyền hạn Premium đang kích hoạt")
    @GetMapping("/subscriptions/status")
    public ResponseEntity<ApiResponse> getSubscriptionStatus(@RequestParam(defaultValue = "1") Long userId) {
        SubscriptionStatusResponseDTO status = subscriptionService.getSubscriptionStatus(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy trạng thái gói dịch vụ thành công")
                .data(status)
                .build());
    }
}
