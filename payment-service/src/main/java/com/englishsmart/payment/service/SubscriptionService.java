package com.englishsmart.payment.service;

import com.englishsmart.payment.dto.request.SubscribeRequestDTO;
import com.englishsmart.payment.dto.response.AdminOrderDTO;
import com.englishsmart.payment.dto.response.AdminPremiumStatsDTO;
import com.englishsmart.payment.dto.response.AdminRevenueStatsDTO;
import com.englishsmart.payment.dto.response.CouponDTO;
import com.englishsmart.payment.dto.response.InvoiceDetailDTO;
import com.englishsmart.payment.dto.response.SubscriptionPlanDTO;
import com.englishsmart.payment.dto.response.SubscriptionStatusResponseDTO;

import java.util.List;
import java.util.Map;

public interface SubscriptionService {

    List<SubscriptionPlanDTO> getPlans();

    List<SubscriptionPlanDTO> getPlansByTarget(String target);

    Map<String, Object> getAllPlansForAdmin();

    AdminPremiumStatsDTO getAdminStats();

    List<CouponDTO> getCoupons();

    CouponDTO createCoupon(CouponDTO dto);

    void deleteCoupon(Long id);

    SubscriptionPlanDTO saveOrUpdatePlan(SubscriptionPlanDTO dto);

    List<SubscriptionPlanDTO> batchSavePlans(List<SubscriptionPlanDTO> dtoList);

    void deletePlan(String planId);

    SubscriptionStatusResponseDTO subscribePlan(Long userId, SubscribeRequestDTO request);

    /** Đăng ký gói theo vai trò thật của người mua (TEACHER chỉ mua gói giáo viên, STUDENT chỉ mua gói học viên). */
    SubscriptionStatusResponseDTO subscribePlan(Long userId, String userRole, SubscribeRequestDTO request);

    /** Hủy gói đang dùng ngay lập tức và gửi yêu cầu hoàn tiền đơn đã thanh toán gần nhất (admin duyệt thủ công). */
    SubscriptionStatusResponseDTO cancelAndRequestRefund(Long userId, String reason, String bankName, String accountNumber, String accountHolderName);

    SubscriptionStatusResponseDTO getSubscriptionStatus(Long userId);

    SubscriptionStatusResponseDTO cancelRenewal(Long userId);

    SubscriptionStatusResponseDTO resumeRenewal(Long userId);

    /**
     * Returns the resolved quota limits for a teacher based on their active subscription plan.
     * Used by teacher-service to enforce class/student limits before creating classes.
     */
    SubscriptionStatusResponseDTO getTeacherQuota(Long teacherId);

    AdminRevenueStatsDTO getRevenueStats();

    List<Map<String, Object>> getRevenueByMonth();

    Map<String, Object> getAdminOrders(int page, int size, String search, String status, String planType);

    AdminOrderDTO refundOrder(Long orderId, String reason);

    AdminOrderDTO getOrderById(Long orderId);

    InvoiceDetailDTO getInvoiceDetail(Long orderId);

    InvoiceDetailDTO getInvoiceDetailByNumber(String invoiceNumber);

    List<AdminOrderDTO> getUserOrders(Long userId);

    AdminOrderDTO requestRefund(Long orderId, Long userId, String reason, String bankName, String accountNumber, String accountHolderName);

    AdminOrderDTO rejectRefund(Long orderId, String reason);

    AdminOrderDTO updateInvoiceInfo(Long orderId, Long userId, String customerTaxCode, String companyName, String customerAddress, String customerEmail);

    void activateSubscriptionForOrder(com.englishsmart.payment.entity.Order order);

    SubscriptionStatusResponseDTO adminGrantPlan(Long targetUserId, Integer planId, Integer durationDays, String reason, Long adminId);

    SubscriptionStatusResponseDTO adminGrantPlan(Long targetUserId, Integer planId, Integer durationDays, String reason, Long adminId, java.util.Map<String, Object> extraData);

    com.englishsmart.payment.dto.response.CouponValidationResponseDTO validateCoupon(String code, java.math.BigDecimal planPrice);
}
