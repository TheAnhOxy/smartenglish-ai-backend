package com.englishsmart.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "subscription_plans", schema = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionPlan {

    @Id
    @Column(length = 50)
    private String id;

    @Column(name = "target_type", length = 20, nullable = false)
    private String targetType; // 'STUDENT', 'TEACHER', 'BUNDLE'

    @Column(length = 100, nullable = false)
    private String name;

    @Column(length = 50)
    private String badge;

    @Column(name = "price_monthly", precision = 12, scale = 2)
    private BigDecimal priceMonthly;

    @Column(name = "price_yearly", precision = 12, scale = 2)
    private BigDecimal priceYearly;

    @Column(name = "duration_months")
    private Integer durationMonths;

    @Column(name = "max_classes")
    private Integer maxClasses;

    @Column(name = "max_students")
    private Integer maxStudents;

    @Column(name = "daily_ai_chat")
    private Integer dailyAiChat;

    @Column(name = "daily_ai_speaking")
    private Integer dailyAiSpeaking;

    @Column(name = "weekly_ai_writing")
    private Integer weeklyAiWriting;

    @Column(name = "daily_ai_scan")
    private Integer dailyAiScan;

    @Column(name = "ai_quota_monthly")
    private Integer aiQuotaMonthly;

    @Column(name = "is_popular")
    private Boolean isPopular;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Map<String, Object>> features;

    @CreationTimestamp
    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
}
