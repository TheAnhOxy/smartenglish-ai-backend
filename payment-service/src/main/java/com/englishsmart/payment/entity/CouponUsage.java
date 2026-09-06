package com.englishsmart.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "coupon_usages", schema = "payment")
@IdClass(CouponUsageId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CouponUsage {
    @Id
    @Column(name = "coupon_id")
    private Long couponId; // Mã giảm giá được dùng

    @Id
    @Column(name = "order_id")
    private Long orderId; // Đơn hàng áp dụng

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_id", insertable = false, updatable = false)
    private Coupon coupon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", insertable = false, updatable = false)
    private Order order;

    @Column(nullable = false)
    private Long userId; // Người dùng áp dụng

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime usedAt; // Thời điểm áp dụng mã
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class CouponUsageId implements Serializable {
    private Long couponId;
    private Long orderId;
}
