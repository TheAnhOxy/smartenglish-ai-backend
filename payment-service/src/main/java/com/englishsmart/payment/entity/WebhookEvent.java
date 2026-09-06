package com.englishsmart.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(name = "webhook_events", schema = "payment", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"gateway", "gateway_event_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính sự kiện webhook

    @Column(nullable = false, length = 20)
    private String gateway; // Cổng gửi webhook (vnpay, momo, stripe...)

    @Column(name = "gateway_event_id", nullable = false, columnDefinition = "TEXT")
    private String gatewayEventId; // ID sự kiện duy nhất phía cổng

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order; // Đơn hàng liên đới (nếu có)

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> payload; // Toàn bộ payload nguyên bản

    private OffsetDateTime processedAt; // Thời điểm hoàn thành xử lý

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm tiếp nhận webhook
}
