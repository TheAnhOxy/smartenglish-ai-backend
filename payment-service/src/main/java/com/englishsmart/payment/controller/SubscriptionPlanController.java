package com.englishsmart.payment.controller;

import com.englishsmart.payment.dto.request.AdminRefundRequestDTO;
import com.englishsmart.payment.dto.request.SubscribeRequestDTO;
import com.englishsmart.payment.dto.request.UpdateInvoiceInfoRequestDTO;
import com.englishsmart.payment.dto.request.UserRefundRequestDTO;
import com.englishsmart.payment.dto.response.AdminOrderDTO;
import com.englishsmart.payment.dto.response.AdminPremiumStatsDTO;
import com.englishsmart.payment.dto.response.AdminRevenueStatsDTO;
import com.englishsmart.payment.dto.response.ApiResponse;
import com.englishsmart.payment.dto.response.CouponDTO;
import com.englishsmart.payment.dto.response.InvoiceDetailDTO;
import com.englishsmart.payment.dto.response.SubscriptionPlanDTO;
import com.englishsmart.payment.dto.response.SubscriptionStatusResponseDTO;
import com.englishsmart.payment.service.SubscriptionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping
@RequiredArgsConstructor
@Tag(name = "Subscription Plans & Admin", description = "APIs quản lý và đăng ký gói dịch vụ")
public class SubscriptionPlanController {

    private final SubscriptionService subscriptionService;
    private final ObjectMapper objectMapper;

    @Operation(summary = "Lấy toàn bộ cấu hình gói dành cho Admin Dashboard", description = "Lấy tất cả các gói giáo viên, học viên, mua sỉ")
    @GetMapping({"/payment/admin/plans", "/admin/plans"})
    public ResponseEntity<ApiResponse> getAdminPlans() {
        Map<String, Object> allPlans = subscriptionService.getAllPlansForAdmin();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách gói quản trị thành công")
                .data(allPlans)
                .build());
    }

    @Operation(summary = "Lấy thống kê KPI gói dịch vụ thật từ hệ thống", description = "Tính toán doanh thu, thuê bao, coupon từ database")
    @GetMapping({"/payment/admin/stats", "/admin/plans/stats"})
    public ResponseEntity<ApiResponse> getAdminStats() {
        AdminPremiumStatsDTO stats = subscriptionService.getAdminStats();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thống kê gói thành công")
                .data(stats)
                .build());
    }

    @Operation(summary = "Lấy danh sách mã ưu đãi thật từ database", description = "Danh sách coupon đang quản lý")
    @GetMapping({"/payment/admin/coupons", "/admin/coupons"})
    public ResponseEntity<ApiResponse> getCoupons() {
        List<CouponDTO> coupons = subscriptionService.getCoupons();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách mã ưu đãi thành công")
                .data(coupons)
                .build());
    }

    @Operation(summary = "Tạo mã ưu đãi mới", description = "Thêm coupon mới vào database")
    @PostMapping({"/payment/admin/coupons", "/admin/coupons"})
    public ResponseEntity<ApiResponse> createCoupon(@RequestBody CouponDTO dto) {
        CouponDTO saved = subscriptionService.createCoupon(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo mã ưu đãi thành công")
                .data(saved)
                .build());
    }

    @Operation(summary = "Xóa mã ưu đãi", description = "Xóa coupon khỏi database")
    @DeleteMapping({"/payment/admin/coupons/{id}", "/admin/coupons/{id}"})
    public ResponseEntity<ApiResponse> deleteCoupon(@PathVariable Long id) {
        subscriptionService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa mã ưu đãi thành công")
                .data(id)
                .build());
    }

    @Operation(summary = "Lưu/Cập nhật hàng loạt gói dịch vụ (Admin)", description = "Lưu cấu hình sau khi admin chỉnh sửa trên giao diện")
    @PutMapping({"/payment/admin/plans/batch", "/admin/plans/batch"})
    public ResponseEntity<ApiResponse> batchSavePlans(@RequestBody JsonNode payload) {
        List<SubscriptionPlanDTO> plansList = new ArrayList<>();
        if (payload != null) {
            if (payload.isArray()) {
                plansList = objectMapper.convertValue(payload, new TypeReference<List<SubscriptionPlanDTO>>() {});
            } else if (payload.has("data") && payload.get("data").isArray()) {
                plansList = objectMapper.convertValue(payload.get("data"), new TypeReference<List<SubscriptionPlanDTO>>() {});
            } else if (payload.has("plans") && payload.get("plans").isArray()) {
                plansList = objectMapper.convertValue(payload.get("plans"), new TypeReference<List<SubscriptionPlanDTO>>() {});
            } else if (payload.isObject()) {
                SubscriptionPlanDTO single = objectMapper.convertValue(payload, SubscriptionPlanDTO.class);
                plansList.add(single);
            }
        }
        List<SubscriptionPlanDTO> savedPlans = subscriptionService.batchSavePlans(plansList);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật danh sách gói dịch vụ thành công")
                .data(savedPlans)
                .build());
    }

    @Operation(summary = "Lưu hoặc tạo mới một gói dịch vụ", description = "Thêm mới hoặc chỉnh sửa 1 gói dịch vụ")
    @PostMapping({"/payment/admin/plans", "/admin/plans"})
    public ResponseEntity<ApiResponse> savePlan(@RequestBody SubscriptionPlanDTO plan) {
        SubscriptionPlanDTO saved = subscriptionService.saveOrUpdatePlan(plan);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lưu gói dịch vụ thành công")
                .data(saved)
                .build());
    }

    @Operation(summary = "Xóa/Vô hiệu hóa một gói dịch vụ", description = "Xóa gói dịch vụ khỏi danh sách hiển thị")
    @DeleteMapping({"/payment/admin/plans/{id}", "/admin/plans/{id}"})
    public ResponseEntity<ApiResponse> deletePlan(@PathVariable String id) {
        subscriptionService.deletePlan(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa gói dịch vụ thành công")
                .data(id)
                .build());
    }

    @Operation(summary = "Lấy hạn mức gói dịch vụ của Giáo viên", description = "Trả về maxClasses, maxStudents, aiQuotaMonthly cho giáo viên")
    @GetMapping({"/payment/teacher/quota", "/teacher/quota", "/subscriptions/teacher-quota"})
    public ResponseEntity<ApiResponse> getTeacherQuota(
            @RequestParam(name = "teacherId", required = false) Long teacherId,
            @RequestParam(name = "userId", required = false) Long userId
    ) {
        Long targetId = teacherId != null ? teacherId : (userId != null ? userId : 2L);
        SubscriptionStatusResponseDTO quota = subscriptionService.getTeacherQuota(targetId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy hạn mức gói giáo viên thành công")
                .data(quota)
                .build());
    }

    @Operation(summary = "Đăng ký nâng cấp gói Premium", description = "Khởi tạo và đăng ký gói dịch vụ Premium cho tài khoản")
    @PostMapping({"/payment/subscriptions/subscribe", "/subscriptions/subscribe"})
    public ResponseEntity<ApiResponse> subscribePlan(
            @RequestParam(name = "userId", required = false) String userId,
            @Valid @RequestBody SubscribeRequestDTO request
    ) {
        Long parsedUserId = parseUserIdSafe(userId, 1L);
        SubscriptionStatusResponseDTO response = subscriptionService.subscribePlan(parsedUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đăng ký gói Premium thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Kiểm tra trạng thái gói Premium hiện tại", description = "Xem thông tin thuê bao, ngày hết hạn và danh sách quyền hạn Premium đang kích hoạt")
    @GetMapping({"/payment/subscriptions/status", "/subscriptions/status"})
    public ResponseEntity<ApiResponse> getSubscriptionStatus(@RequestParam(name = "userId", required = false) String userId) {
        Long parsedUserId = parseUserIdSafe(userId, 1L);
        SubscriptionStatusResponseDTO status = subscriptionService.getSubscriptionStatus(parsedUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy trạng thái gói dịch vụ thành công")
                .data(status)
                .build());
    }

    @PostMapping({"/payment/subscriptions/cancel-renewal", "/subscriptions/cancel-renewal"})
    @Operation(summary = "Tắt tự động gia hạn", description = "Gói trả phí vẫn dùng đến hết kỳ và tự trở về Starter sau ngày hết hạn")
    public ResponseEntity<ApiResponse> cancelRenewal(@RequestParam(defaultValue = "1") Long userId) {
        SubscriptionStatusResponseDTO status = subscriptionService.cancelRenewal(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã tắt tự động gia hạn. Gói hiện tại vẫn có hiệu lực đến hết kỳ")
                .data(status)
                .build());
    }

    @PostMapping({"/payment/subscriptions/resume-renewal", "/subscriptions/resume-renewal"})
    @Operation(summary = "Bật lại tự động gia hạn", description = "Hủy lịch kết thúc gói vào cuối kỳ khi gói trả phí vẫn còn hiệu lực")
    public ResponseEntity<ApiResponse> resumeRenewal(@RequestParam(defaultValue = "1") Long userId) {
        SubscriptionStatusResponseDTO status = subscriptionService.resumeRenewal(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã bật lại tự động gia hạn")
                .data(status)
                .build());
    }

    @Operation(summary = "Lấy báo cáo doanh thu hệ thống", description = "Tính tổng doanh thu, biểu đồ, AOV, tỷ lệ chuyển đổi")
    @GetMapping({"/admin/revenue/stats", "/payment/admin/revenue/stats"})
    public ResponseEntity<ApiResponse> getRevenueStats() {
        AdminRevenueStatsDTO stats = subscriptionService.getRevenueStats();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy dữ liệu doanh thu thành công")
                .data(stats)
                .build());
    }

    @Operation(summary = "Lấy biểu đồ doanh thu theo 6 tháng gần nhất", description = "Tính doanh thu thực tế từ đơn hàng theo từng tháng")
    @GetMapping({"/admin/revenue/by-month", "/payment/admin/revenue/by-month"})
    public ResponseEntity<ApiResponse> getRevenueByMonth() {
        List<Map<String, Object>> data = subscriptionService.getRevenueByMonth();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy biểu đồ doanh thu thành công")
                .data(data)
                .build());
    }

    @Operation(summary = "Lấy danh sách đơn hàng & giao dịch đối soát", description = "Hỗ trợ phân trang, tìm kiếm và lọc trạng thái giao dịch thật")
    @GetMapping({"/admin/revenue/transactions", "/admin/transactions", "/payment/admin/orders", "/payment/admin/transactions"})
    public ResponseEntity<ApiResponse> getAdminOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String planType
    ) {
        Map<String, Object> ordersData = subscriptionService.getAdminOrders(page, size, search, status, planType);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách giao dịch thành công")
                .data(ordersData)
                .build());
    }

    @Operation(summary = "Xử lý hoàn tiền giao dịch", description = "Cập nhật trạng thái đơn hàng sang REFUNDED")
    @PostMapping({"/admin/orders/{id}/refund", "/admin/transactions/{id}/refund", "/payment/admin/orders/{id}/refund"})
    public ResponseEntity<ApiResponse> refundOrder(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminRefundRequestDTO body
    ) {
        String reason = body != null ? body.getReason() : null;
        AdminOrderDTO refunded = subscriptionService.refundOrder(id, reason);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xử lý hoàn tiền giao dịch thành công")
                .data(refunded)
                .build());
    }

    @Operation(summary = "Từ chối yêu cầu hoàn tiền", description = "Từ chối hoàn tiền giao dịch")
    @PostMapping({"/admin/transactions/{id}/reject-refund", "/payment/admin/orders/{id}/reject-refund"})
    public ResponseEntity<ApiResponse> rejectRefundOrder(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminRefundRequestDTO body
    ) {
        String reason = body != null ? body.getReason() : null;
        AdminOrderDTO rejected = subscriptionService.rejectRefund(id, reason);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã từ chối yêu cầu hoàn tiền")
                .data(rejected)
                .build());
    }

    @Operation(summary = "Người dùng gửi yêu cầu hoàn tiền", description = "Học viên hoặc giáo viên gửi yêu cầu hoàn tiền trong 7 ngày")
    @PostMapping({"/payment/orders/{id}/request-refund", "/payment/user/orders/{id}/request-refund", "/user/orders/{id}/request-refund"})
    public ResponseEntity<ApiResponse> requestRefund(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId,
            @Valid @RequestBody UserRefundRequestDTO body
    ) {
        String reason = body != null ? body.getReason() : null;
        String bankName = body != null ? body.getBankName() : null;
        String accountNumber = body != null ? body.getAccountNumber() : null;
        String accountHolderName = body != null ? body.getAccountHolderName() : null;
        AdminOrderDTO order = subscriptionService.requestRefund(id, userId, reason, bankName, accountNumber, accountHolderName);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã gửi yêu cầu hoàn tiền thành công. Quản trị viên sẽ đối soát và xử lý trong 24-48 giờ.")
                .data(order)
                .build());
    }

    @Operation(summary = "Cập nhật thông tin xuất hóa đơn cơ quan", description = "Cập nhật MST, Tên cơ quan/trường học, Địa chỉ phục vụ hoàn ứng")
    @PutMapping({"/payment/orders/{id}/invoice-info", "/payment/user/orders/{id}/invoice-info", "/user/orders/{id}/invoice-info"})
    public ResponseEntity<ApiResponse> updateInvoiceInfo(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId,
            @Valid @RequestBody UpdateInvoiceInfoRequestDTO body
    ) {
        String customerTaxCode = body != null ? body.getCustomerTaxCode() : null;
        String companyName = body != null ? body.getCompanyName() : null;
        String customerAddress = body != null ? body.getCustomerAddress() : null;
        String customerEmail = body != null ? body.getCustomerEmail() : null;
        AdminOrderDTO order = subscriptionService.updateInvoiceInfo(id, userId, customerTaxCode, companyName, customerAddress, customerEmail);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật thông tin xuất hóa đơn hoàn ứng thành công")
                .data(order)
                .build());
    }

    @Operation(summary = "Xem chi tiết một giao dịch đơn hàng", description = "Lấy dữ liệu chi tiết giao dịch theo ID")
    @GetMapping({"/payment/orders/{id}", "/admin/orders/{id}", "/payment/transactions/{id}", "/admin/transactions/{id}"})
    public ResponseEntity<ApiResponse> getOrderById(@PathVariable Long id) {
        AdminOrderDTO order = subscriptionService.getOrderById(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin giao dịch thành công")
                .data(order)
                .build());
    }

    @Operation(summary = "Xem chi tiết hóa đơn điện tử của giao dịch", description = "Lấy thông tin xuất hóa đơn đỏ điện tử chuẩn SmartEnglish AI")
    @GetMapping({"/payment/orders/{id}/invoice", "/admin/orders/{id}/invoice", "/payment/transactions/{id}/invoice", "/admin/transactions/{id}/invoice"})
    public ResponseEntity<ApiResponse> getInvoiceDetail(@PathVariable Long id) {
        InvoiceDetailDTO invoice = subscriptionService.getInvoiceDetail(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy dữ liệu hóa đơn điện tử thành công")
                .data(invoice)
                .build());
    }

    @Operation(summary = "Tra cứu hóa đơn điện tử theo mã số hóa đơn", description = "Tra cứu hóa đơn theo định dạng INV-XXXX")
    @GetMapping({"/payment/invoices/{invoiceNumber}", "/admin/invoices/{invoiceNumber}"})
    public ResponseEntity<ApiResponse> getInvoiceByNumber(@PathVariable String invoiceNumber) {
        InvoiceDetailDTO invoice = subscriptionService.getInvoiceDetailByNumber(invoiceNumber);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Tra cứu hóa đơn thành công")
                .data(invoice)
                .build());
    }

    @Operation(summary = "Lấy lịch sử giao dịch và hóa đơn của người dùng hiện tại", description = "Danh sách hóa đơn của học viên hoặc giáo viên")
    @GetMapping({"/payment/user/orders", "/payment/subscriptions/orders", "/subscriptions/orders", "/admin/user/{userId}/orders"})
    public ResponseEntity<ApiResponse> getUserOrders(
            @RequestParam(required = false) Long userId,
            @PathVariable(required = false) Long userIdInPath
    ) {
        Long targetId = userIdInPath != null ? userIdInPath : (userId != null ? userId : 2L);
        List<AdminOrderDTO> orders = subscriptionService.getUserOrders(targetId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy lịch sử giao dịch thành công")
                .data(orders)
                .build());
    }

    private Long parseUserIdSafe(String userIdRaw, Long defaultId) {
        if (userIdRaw == null || userIdRaw.isBlank()) {
            return defaultId;
        }
        try {
            return Long.parseLong(userIdRaw.trim());
        } catch (NumberFormatException e) {
            // Hỗ trợ map ID demo giả lập của mobile sang ID số tương ứng trong DB
            if (userIdRaw.contains("11111111") || userIdRaw.toLowerCase().contains("student")) {
                return 3L; // Học viên demo Nguyễn Thế Anh (userId: 3)
            } else if (userIdRaw.contains("22222222") || userIdRaw.toLowerCase().contains("teacher")) {
                return 2L; // Giáo viên demo John Smith (userId: 2)
            }
            return defaultId;
        }
    }
}

