package com.englishsmart.learning.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LessonAccessPolicyTest {

    @Test
    void chiKhoaBaiCuaKhoaPremiumKhongPhaiHocThu() {
        assertThat(LessonAccessPolicy.isLocked(true, false)).isTrue();
        assertThat(LessonAccessPolicy.isLocked(true, null)).isTrue();
        assertThat(LessonAccessPolicy.isLocked(true, true)).isFalse();
        assertThat(LessonAccessPolicy.isLocked(false, false)).isFalse();
        assertThat(LessonAccessPolicy.isLocked(null, false)).isFalse();
    }

    @Test
    void hocVienMienPhiVaKhachKhongDuocMo() {
        assertThat(LessonAccessPolicy.canAccessPremium("STUDENT", "FREE")).isFalse();
        assertThat(LessonAccessPolicy.canAccessPremium(null, null)).isFalse();
    }

    @Test
    void premiumConHanVaNhanSuDuocMo() {
        assertThat(LessonAccessPolicy.canAccessPremium("STUDENT", "PREMIUM_MONTHLY")).isTrue();
        assertThat(LessonAccessPolicy.canAccessPremium("student", "lifetime")).isTrue();
        assertThat(LessonAccessPolicy.canAccessPremium("ROLE_TEACHER", "FREE")).isTrue();
        assertThat(LessonAccessPolicy.canAccessPremium("ADMIN", "FREE")).isTrue();
    }
}
