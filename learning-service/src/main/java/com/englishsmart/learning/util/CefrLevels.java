package com.englishsmart.learning.util;

import java.util.List;
import java.util.Locale;

/** Thứ bậc trình độ CEFR, dùng để so sánh kết quả kiểm tra đầu vào với cấp độ của khóa học. */
public final class CefrLevels {

    private static final List<String> ORDER = List.of("A1", "A2", "B1", "B2", "C1", "C2");

    private CefrLevels() {}

    /** Trả về thứ bậc 0..5, hoặc -1 nếu không nhận ra trình độ. */
    public static int rank(String level) {
        if (level == null) return -1;
        String normalized = level.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() > 2) normalized = normalized.substring(0, 2);
        return ORDER.indexOf(normalized);
    }
}
