package com.smartenglish.auth.util;

import com.smartenglish.auth.enums.SubscriptionPlan;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EffectivePlanTest {

    private final OffsetDateTime now = OffsetDateTime.parse("2026-11-21T12:00:00Z");

    @Test
    void goiThangDaHetHanTinhLaFree() {
        assertThat(EffectivePlan.of(SubscriptionPlan.PREMIUM_MONTHLY, now.minusDays(8), now)).isEqualTo(SubscriptionPlan.FREE);
    }

    @Test
    void goiConHanGiuNguyen() {
        assertThat(EffectivePlan.of(SubscriptionPlan.PREMIUM_YEARLY, now.plusDays(30), now)).isEqualTo(SubscriptionPlan.PREMIUM_YEARLY);
        assertThat(EffectivePlan.of(SubscriptionPlan.TEACHER_PRO, now.plusDays(1), now)).isEqualTo(SubscriptionPlan.TEACHER_PRO);
    }

    @Test
    void tronDoiVaMienPhiKhongXetHan() {
        assertThat(EffectivePlan.of(SubscriptionPlan.LIFETIME, now.minusYears(1), now)).isEqualTo(SubscriptionPlan.LIFETIME);
        assertThat(EffectivePlan.of(null, null, now)).isEqualTo(SubscriptionPlan.FREE);
    }
}
