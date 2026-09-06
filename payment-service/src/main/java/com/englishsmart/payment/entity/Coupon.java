package com.englishsmart.payment.entity;

import com.englishsmart.payment.enums.CouponType;
import com.englishsmart.payment.enums.DiscountType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "coupons", schema = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính mã giảm giá

    @Column(length = 30, unique = true)
    private String code; // Mã code giảm giá nhập vào

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private DiscountType discountType; // Kiểu giảm: percent hoặc fixed tiền mặt

    @Column(precision = 12, scale = 2)
    private BigDecimal discountValue; // Giá trị giảm

    private Integer maxUses; // Số lượt dùng tối đa trên hệ thống

    private Integer usedCount; // Số lượt đã được áp dụng thực tế

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "integer[]")
    private List<Integer> planIds; // Danh sách ID gói dịch vụ được áp dụng

    @Column(name = "min_order_vnd", precision = 12, scale = 2)
    private BigDecimal minOrderVnd; // Giá trị đơn hàng tối thiểu để hợp lệ

    private OffsetDateTime validFrom; // Thời điểm bắt đầu hiệu lực

    private OffsetDateTime validUntil; // Thời điểm hết hạn

    private Integer maxUsesPerUser; // Số lần tối đa một người được dùng

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CouponType couponType; // Loại coupon

    private Boolean firstPurchaseOnly; // Chỉ dành riêng cho đơn hàng đầu tiên

    @OneToMany(mappedBy = "coupon", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<CouponUsage> usages;
}
