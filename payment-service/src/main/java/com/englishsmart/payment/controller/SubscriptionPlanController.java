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
import com.englishsmart.payment.security.AuthenticatedUser;
import com.englishsmart.payment.security.JwtIdentityService;
import com.englishsmart.payment.service.SubscriptionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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
    private final JwtIdentityService identityService;

    @Value("${app.internal.secret}")
    private String internalSecret;

    @Operation(summary = "Lấy danh sách gói dịch vụ công khai", description = "Dành cho học viên/giáo viên xem trên app/web paywall")
    @GetMapping({"/payment/plans", "/plans"})
    public ResponseEntity<ApiResponse> getPublicPlans(@RequestParam(required = false) String target) {
        List<SubscriptionPlanDTO> plans = (target != null && !target.isBlank())
                ? subscriptionService.getPlansByTarget(target)
                : subscriptionService.getPlans();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách gói thành công")
                .data(plans)
                .build());
    }

    @Operation(summary = "Lấy toàn bộ cấu hình gói dành cho Admin Dashboard", description = "Lấy tất cả các gói giáo viên, học viên, mua sỉ")
    @GetMapping({"/payment/admin/plans", "/admin/plans"})
    public ResponseEntity<ApiResponse> getAdminPlans(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        identityService.requireAdmin(authorization);
        Map<String, Object> allPlans = subscriptionService.getAllPlansForAdmin();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách gói quản trị thành công")
                .data(allPlans)
                .build());
    }

    @Operation(summary = "Lấy thống kê KPI gói dịch vụ thật từ hệ thống", description = "Tính toán doanh thu, thuê bao, coupon từ database")
    @GetMapping({"/payment/admin/stats", "/admin/plans/stats"})
    public ResponseEntity<ApiResponse> getAdminStats(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        identityService.requireAdmin(authorization);
        AdminPremiumStatsDTO stats = subscriptionService.getAdminStats();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thống kê gói thành công")
                .data(stats)
                .build());
    }

    @Operation(summary = "Lấy danh sách mã ưu đãi thật từ database", description = "Danh sách coupon đang quản lý")
    @GetMapping({"/payment/admin/coupons", "/admin/coupons"})
    public ResponseEntity<ApiResponse> getCoupons(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        identityService.requireAdmin(authorization);
        List<CouponDTO> coupons = subscriptionService.getCoupons();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách mã ưu đãi thành công")
                .data(coupons)
                .build());
    }

    @Operation(summary = "Tạo mã ưu đãi mới", description = "Thêm coupon mới vào database")
    @PostMapping({"/payment/admin/coupons", "/admin/coupons"})
    public ResponseEntity<ApiResponse> createCoupon(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody CouponDTO dto
    ) {
        identityService.requireAdmin(authorization);
        CouponDTO saved = subscriptionService.createCoupon(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Tạo mã ưu đãi thành công")
                .data(saved)
                .build());
    }

    @Operation(summary = "Xóa mã ưu đãi", description = "Xóa coupon khỏi database")
    @DeleteMapping({"/payment/admin/coupons/{id}", "/admin/coupons/{id}"})
    public ResponseEntity<ApiResponse> deleteCoupon(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id
    ) {
        identityService.requireAdmin(authorization);
        subscriptionService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xóa mã ưu đãi thành công")
                .data(id)
                .build());
    }

    @Operation(summary = "Kiểm tra và tính toán giảm giá của mã ưu đãi", description = "Kiểm tra tính hợp lệ của mã coupon/voucher và trả về số tiền được giảm")
    @GetMapping({"/payment/coupons/validate", "/coupons/validate"})
    public ResponseEntity<ApiResponse> validateCoupon(
            @RequestParam("code") String code,
            @RequestParam(value = "planPrice", required = false) java.math.BigDecimal planPrice
    ) {
        com.englishsmart.payment.dto.response.CouponValidationResponseDTO result = subscriptionService.validateCoupon(code, planPrice);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message(result.isValid() ? "Áp dụng mã ưu đãi thành công" : "Mã ưu đãi không hợp lệ")
                .data(result)
                .build());
    }

    @Operation(summary = "Lưu/Cập nhật hàng loạt gói dịch vụ (Admin)", description = "Lưu cấu hình sau khi admin chỉnh sửa trên giao diện")
    @PutMapping({"/payment/admin/plans/batch", "/admin/plans/batch"})
    public ResponseEntity<ApiResponse> batchSavePlans(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody JsonNode payload
    ) {
        identityService.requireAdmin(authorization);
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
    public ResponseEntity<ApiResponse> savePlan(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody SubscriptionPlanDTO plan
    ) {
        identityService.requireAdmin(authorization);
        SubscriptionPlanDTO saved = subscriptionService.saveOrUpdatePlan(plan);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lưu gói dịch vụ thành công")
                .data(saved)
                .build());
    }

    @Operation(summary = "Xóa/Vô hiệu hóa một gói dịch vụ", description = "Xóa gói dịch vụ khỏi danh sách hiển thị")
    @DeleteMapping({"/payment/admin/plans/{id}", "/admin/plans/{id}"})
    public ResponseEntity<ApiResponse> deletePlan(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String id
    ) {
        identityService.requireAdmin(authorization);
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
            @RequestHeader(value = "X-Internal-Service", required = false) String internalServiceHeader,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(name = "teacherId", required = false) Long teacherId
    ) {
        Long effectiveTeacherId;
        if (internalServiceHeader != null && internalServiceHeader.equals(internalSecret)) {
            if (teacherId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "teacherId không được để trống khi xác thực qua dịch vụ nội bộ");
            }
            effectiveTeacherId = teacherId;
        } else {
            AuthenticatedUser actor = identityService.requireTeacher(authorization);
            effectiveTeacherId = (actor.isAdmin() && teacherId != null) ? teacherId : actor.id();
        }
        SubscriptionStatusResponseDTO quota = subscriptionService.getTeacherQuota(effectiveTeacherId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy hạn mức gói giáo viên thành công")
                .data(quota)
                .build());
    }

    @Operation(summary = "Đăng ký nâng cấp gói Premium", description = "Khởi tạo và đăng ký gói dịch vụ Premium cho tài khoản")
    @PostMapping({"/payment/subscriptions/subscribe", "/subscriptions/subscribe"})
    public ResponseEntity<ApiResponse> subscribePlan(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SubscribeRequestDTO request
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        if (request.getPlanId() != null && request.getPlanId() <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gói Starter được tự động áp dụng khi gói trả phí hết hạn, không hỗ trợ mua hoặc chuyển thủ công");
        }
        SubscriptionStatusResponseDTO response = subscriptionService.subscribePlan(actor.id(), actor.role(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đăng ký gói Premium thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Hủy gói đang dùng và yêu cầu hoàn tiền", description = "Hủy ngay, gửi email xác nhận; admin duyệt hoàn tiền thủ công")
    @PostMapping({"/payment/subscriptions/cancel-and-refund", "/subscriptions/cancel-and-refund"})
    public ResponseEntity<ApiResponse> cancelAndRequestRefund(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        java.util.function.Function<String, String> field = key ->
                body != null && body.get(key) != null ? body.get(key).toString() : null;
        SubscriptionStatusResponseDTO status = subscriptionService.cancelAndRequestRefund(
                actor.id(), field.apply("reason"), field.apply("bankName"),
                field.apply("accountNumber"), field.apply("accountHolderName"));
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã hủy gói. Yêu cầu hoàn tiền đang chờ xử lý")
                .data(status)
                .build());
    }

    @Operation(summary = "Kiểm tra trạng thái gói Premium hiện tại", description = "Xem thông tin thuê bao, ngày hết hạn và danh sách quyền hạn Premium đang kích hoạt")
    @GetMapping({"/payment/subscriptions/status", "/subscriptions/status"})
    public ResponseEntity<ApiResponse> getSubscriptionStatus(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        SubscriptionStatusResponseDTO status = subscriptionService.getSubscriptionStatus(actor.id());
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy trạng thái gói dịch vụ thành công")
                .data(status)
                .build());
    }

    @PostMapping({"/payment/subscriptions/cancel-renewal", "/subscriptions/cancel-renewal"})
    @Operation(summary = "Tắt tự động gia hạn", description = "Gói trả phí vẫn dùng đến hết kỳ và tự trở về Starter sau ngày hết hạn")
    public ResponseEntity<ApiResponse> cancelRenewal(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        SubscriptionStatusResponseDTO status = subscriptionService.cancelRenewal(actor.id());
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã tắt tự động gia hạn. Gói hiện tại vẫn có hiệu lực đến hết kỳ")
                .data(status)
                .build());
    }

    @PostMapping({"/payment/subscriptions/resume-renewal", "/subscriptions/resume-renewal"})
    @Operation(summary = "Bật lại tự động gia hạn", description = "Hủy lịch kết thúc gói vào cuối kỳ khi gói trả phí vẫn còn hiệu lực")
    public ResponseEntity<ApiResponse> resumeRenewal(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        SubscriptionStatusResponseDTO status = subscriptionService.resumeRenewal(actor.id());
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã bật lại tự động gia hạn")
                .data(status)
                .build());
    }

    @Operation(summary = "Lấy báo cáo doanh thu hệ thống", description = "Tính tổng doanh thu, biểu đồ, AOV, tỷ lệ chuyển đổi")
    @GetMapping({"/admin/revenue/stats", "/payment/admin/revenue/stats"})
    public ResponseEntity<ApiResponse> getRevenueStats(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Internal-Service", required = false) String internalServiceHeader
    ) {
        if (internalServiceHeader == null || !internalServiceHeader.equals(internalSecret)) {
            identityService.requireAdmin(authorization);
        }
        AdminRevenueStatsDTO stats = subscriptionService.getRevenueStats();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy dữ liệu doanh thu thành công")
                .data(stats)
                .build());
    }

    @Operation(summary = "Lấy biểu đồ doanh thu theo 6 tháng gần nhất", description = "Tính doanh thu thực tế từ đơn hàng theo từng tháng")
    @GetMapping({"/admin/revenue/by-month", "/payment/admin/revenue/by-month"})
    public ResponseEntity<ApiResponse> getRevenueByMonth(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Internal-Service", required = false) String internalServiceHeader
    ) {
        if (internalServiceHeader == null || !internalServiceHeader.equals(internalSecret)) {
            identityService.requireAdmin(authorization);
        }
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String planType
    ) {
        identityService.requireAdmin(authorization);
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminRefundRequestDTO body
    ) {
        identityService.requireAdmin(authorization);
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminRefundRequestDTO body
    ) {
        identityService.requireAdmin(authorization);
        String reason = body != null ? body.getReason() : null;
        AdminOrderDTO rejected = subscriptionService.rejectRefund(id, reason);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã từ chối yêu cầu hoàn tiền")
                .data(rejected)
                .build());
    }

    @Operation(summary = "Admin cấp quyền gói dịch vụ cho người dùng (có audit)", description = "Chỉ dành cho ADMIN")
    @PostMapping({"/payment/admin/users/{userId}/grant-plan", "/admin/users/{userId}/grant-plan"})
    public ResponseEntity<ApiResponse> adminGrantPlan(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long userId,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        AuthenticatedUser admin = identityService.requireAdmin(authorization);
        Integer planId = body != null && body.get("planId") != null ? Integer.parseInt(body.get("planId").toString()) : 2;
        Integer durationDays = body != null && body.get("durationDays") != null ? Integer.parseInt(body.get("durationDays").toString()) : 30;
        String reason = body != null && body.get("reason") != null ? body.get("reason").toString() : "Admin manual grant";

        SubscriptionStatusResponseDTO response = subscriptionService.adminGrantPlan(userId, planId, durationDays, reason, admin.id(), body);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cấp gói dịch vụ cho người dùng thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Người dùng gửi yêu cầu hoàn tiền", description = "Học viên hoặc giáo viên gửi yêu cầu hoàn tiền trong 7 ngày")
    @PostMapping({"/payment/orders/{id}/request-refund", "/payment/user/orders/{id}/request-refund", "/user/orders/{id}/request-refund"})
    public ResponseEntity<ApiResponse> requestRefund(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody UserRefundRequestDTO body
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        AdminOrderDTO existingOrder = subscriptionService.getOrderById(id);
        if (!actor.isAdmin() && !existingOrder.getUserId().equals(actor.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền yêu cầu hoàn tiền cho đơn hàng của người dùng khác");
        }

        String reason = body != null ? body.getReason() : null;
        String bankName = body != null ? body.getBankName() : null;
        String accountNumber = body != null ? body.getAccountNumber() : null;
        String accountHolderName = body != null ? body.getAccountHolderName() : null;
        AdminOrderDTO order = subscriptionService.requestRefund(id, actor.id(), reason, bankName, accountNumber, accountHolderName);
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
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody UpdateInvoiceInfoRequestDTO body
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        AdminOrderDTO existingOrder = subscriptionService.getOrderById(id);
        if (!actor.isAdmin() && !existingOrder.getUserId().equals(actor.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền cập nhật hóa đơn cho đơn hàng của người dùng khác");
        }

        String customerTaxCode = body != null ? body.getCustomerTaxCode() : null;
        String companyName = body != null ? body.getCompanyName() : null;
        String customerAddress = body != null ? body.getCustomerAddress() : null;
        String customerEmail = body != null ? body.getCustomerEmail() : null;
        AdminOrderDTO order = subscriptionService.updateInvoiceInfo(id, actor.id(), customerTaxCode, companyName, customerAddress, customerEmail);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật thông tin xuất hóa đơn hoàn ứng thành công")
                .data(order)
                .build());
    }

    @Operation(summary = "Xem chi tiết một giao dịch đơn hàng", description = "Lấy dữ liệu chi tiết giao dịch theo ID")
    @GetMapping({"/payment/orders/{id}", "/admin/orders/{id}", "/payment/transactions/{id}", "/admin/transactions/{id}"})
    public ResponseEntity<ApiResponse> getOrderById(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        AdminOrderDTO order = subscriptionService.getOrderById(id);
        if (!actor.isAdmin() && !order.getUserId().equals(actor.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem thông tin giao dịch của người dùng khác");
        }
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin giao dịch thành công")
                .data(order)
                .build());
    }

    @Operation(summary = "Xem chi tiết hóa đơn điện tử của giao dịch", description = "Lấy thông tin xuất hóa đơn đỏ điện tử chuẩn SmartEnglish AI")
    @GetMapping({"/payment/orders/{id}/invoice", "/admin/orders/{id}/invoice", "/payment/transactions/{id}/invoice", "/admin/transactions/{id}/invoice"})
    public ResponseEntity<ApiResponse> getInvoiceDetail(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        AdminOrderDTO order = subscriptionService.getOrderById(id);
        if (!actor.isAdmin() && !order.getUserId().equals(actor.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem hóa đơn của người dùng khác");
        }
        InvoiceDetailDTO invoice = subscriptionService.getInvoiceDetail(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy dữ liệu hóa đơn điện tử thành công")
                .data(invoice)
                .build());
    }

    @Operation(summary = "Tra cứu hóa đơn điện tử theo mã số hóa đơn", description = "Tra cứu hóa đơn theo định dạng INV-XXXX")
    @GetMapping({"/payment/invoices/{invoiceNumber}", "/admin/invoices/{invoiceNumber}"})
    public ResponseEntity<ApiResponse> getInvoiceByNumber(
            @PathVariable String invoiceNumber,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        InvoiceDetailDTO invoice = subscriptionService.getInvoiceDetailByNumber(invoiceNumber);
        if (!actor.isAdmin() && invoice != null && invoice.getOrderId() != null) {
            AdminOrderDTO order = subscriptionService.getOrderById(invoice.getOrderId());
            if (!order.getUserId().equals(actor.id())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền tra cứu hóa đơn của người dùng khác");
            }
        }
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Tra cứu hóa đơn thành công")
                .data(invoice)
                .build());
    }

    @Operation(summary = "Lấy lịch sử giao dịch và hóa đơn của người dùng hiện tại", description = "Danh sách hóa đơn của học viên hoặc giáo viên từ JWT")
    @GetMapping({"/payment/user/orders", "/payment/subscriptions/orders", "/subscriptions/orders"})
    public ResponseEntity<ApiResponse> getUserOrders(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        List<AdminOrderDTO> orders = subscriptionService.getUserOrders(actor.id());
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy lịch sử giao dịch thành công")
                .data(orders)
                .build());
    }

    @Operation(summary = "Admin lấy lịch sử giao dịch của một người dùng bất kỳ", description = "Chỉ dành cho ADMIN")
    @GetMapping({"/admin/user/{userId}/orders", "/admin/users/{userId}/orders", "/payment/admin/users/{userId}/orders"})
    public ResponseEntity<ApiResponse> getAdminUserOrders(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long userId
    ) {
        identityService.requireAdmin(authorization);
        List<AdminOrderDTO> orders = subscriptionService.getUserOrders(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy lịch sử giao dịch của người dùng thành công")
                .data(orders)
                .build());
    }
}
