package com.smartenglish.auth.util;

import com.smartenglish.auth.enums.SubscriptionPlan;

import java.time.OffsetDateTime;

/**
 * Gói đang có hiệu lực của người dùng. Gói trả phí có hạn mà đã quá hạn được tính là FREE,
 * để mọi dịch vụ đọc claim "plan" trong JWT (vd. ai-practice giới hạn lượt luyện nói)
 * cho kết quả giống app mobile, kể cả trước khi job hạ gói định kỳ kịp chạy.
 */
public final class EffectivePlan {

    private EffectivePlan() {}

    public static SubscriptionPlan of(SubscriptionPlan plan, OffsetDateTime expiresAt, OffsetDateTime now) {
        if (plan == null) return SubscriptionPlan.FREE;
        if (plan == SubscriptionPlan.FREE || plan == SubscriptionPlan.LIFETIME) return plan;
        if (expiresAt != null && !expiresAt.isAfter(now)) return SubscriptionPlan.FREE;
        return plan;
    }
}
