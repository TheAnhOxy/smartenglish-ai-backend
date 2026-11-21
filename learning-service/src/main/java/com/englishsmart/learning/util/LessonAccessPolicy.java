package com.englishsmart.learning.util;

import java.util.Locale;
import java.util.Set;

/**
 * Quyền xem nội dung bài học của khóa học trả phí.
 * Bài bị khoá khi khóa học là Premium và bài không phải bài học thử (isFreePreview).
 * Được mở: quản trị viên, giáo viên (người soạn nội dung) và học viên có gói Premium còn hạn
 * (claim "plan" trong JWT đã tính hạn dùng, gói hết hạn được ghi là FREE).
 */
public final class LessonAccessPolicy {

    public static final String LOCKED_MESSAGE = "Bài học này dành cho học viên Premium. Nâng cấp gói để tiếp tục học.";

    private static final Set<String> PREMIUM_PLANS = Set.of("PREMIUM_MONTHLY", "PREMIUM_YEARLY", "LIFETIME");
    private static final Set<String> STAFF_ROLES = Set.of("ADMIN", "SUPER_ADMIN", "TEACHER");

    private LessonAccessPolicy() {}

    public static boolean isLocked(Boolean coursePremium, Boolean freePreview) {
        return Boolean.TRUE.equals(coursePremium) && !Boolean.TRUE.equals(freePreview);
    }

    public static boolean canAccessPremium(String role, String plan) {
        return STAFF_ROLES.contains(normalize(role)) || PREMIUM_PLANS.contains(normalize(plan));
    }

    private static String normalize(String value) {
        if (value == null) return "";
        String v = value.trim().toUpperCase(Locale.ROOT);
        return v.startsWith("ROLE_") ? v.substring(5) : v;
    }
}
